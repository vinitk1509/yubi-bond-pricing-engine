# System Architecture & Domain Analysis

**Project**: Yubi Bond Pricing Engine  
**Architecture Style**: Modular Monolithic Java 21 / Spring Boot 3.x Backend  
**Database**: PostgreSQL with Flyway Migrations

---

## 1. Architectural Rationale: Why a Modular Monolith?

A **modular monolith** is the optimal architecture for a deterministic, high-throughput bond pricing engine:
1. **Zero Serialization Overhead on the Hot Path**: Cash-flow generation, day-count fraction calculation, curve interpolation, and present-value summation execute in-process with zero RPC/HTTP hops.
2. **Strict Transactional Consistency**: Storing a `PricingResult` alongside its itemized `PricingCashFlow` rows and linking it to an immutable `MarketDataSnapshot` happens in a single ACID PostgreSQL transaction.
3. **Clean Module Boundaries**: Pure financial domain and quantitative math live in framework-agnostic packages (`domain`, `engine`, `elasticity`) with zero Spring or JPA annotations, making them trivially testable and portable.
4. **Operational Simplicity**: Builds and boots as a single container alongside PostgreSQL via `docker compose up --build`, easily meeting the 3-minute end-to-end execution mandate.

---

## 2. High-Level System Architecture

```mermaid
flowchart LR
    Client["REST Client / Evaluator"] -->|"HTTPS / JSON"| Controller["REST Controllers (api)"]
    Controller -->|"Validated DTOs"| AppService["Application Services (service)"]
    AppService -->|"Immutable Bond + Curve"| Engine["Core Pricing Engine (engine)"]
    AppService -->|"Price / Qty Observations"| Elasticity["Demand Elasticity Analyzer (elasticity)"]
    Engine -->|"Uses"| Schedule["CashFlowScheduleGenerator & DayCountCalculator"]
    Engine -->|"Uses"| Accrued["AccruedInterestCalculator"]
    AppService -->|"Load Snapshot / Bond"| MarketProvider["MarketDataProvider (marketdata)"]
    AppService -->|"Persist Audit & Results"| Repo["Spring Data JPA Repositories (persistence)"]
    Repo -->|"Flyway-Managed Schema"| DB[("PostgreSQL")]
```

---

## 3. Data & Execution Flows

### 3.1 Pricing Request Flow
1. `PricingController` (`POST /api/v1/pricing/price`) validates the incoming JSON payload via Jakarta Bean Validation.
2. `PricingApplicationService` resolves the `Bond` (inline or by `bondId`) and loads the immutable `MarketDataSnapshot` (by `snapshotId` or latest active curve for currency) via `MarketDataProvider`.
3. `BondPricingEngine` (stateless, thread-safe) executes:
   - `CashFlowScheduleGenerator` generates contractual accrual periods and business-day-adjusted payment dates.
   - `CouponCalculator` computes each coupon using `DayCountCalculator` and appends principal redemption at maturity.
   - Cash flows with adjusted payment date `<= settlementDate` are excluded.
   - `DiscountCurve` performs deterministic `BigDecimal` linear interpolation at `settlementDate` and each future `paymentDate` (rejecting any extrapolation).
   - `AccruedInterestCalculator` computes accrued interest from the current coupon period's unadjusted accrual start date to `settlementDate`.
   - Present values, total dirty monetary value, dirty price per 100, accrued interest per 100, and clean price per 100 are computed.
4. `PricingApplicationService` persists the `PricingResult` and itemized `PricingCashFlow` rows in PostgreSQL for full auditability and reproducibility.

### 3.2 Concurrency & Scaling Model
- **Stateless Hot Path**: `BondPricingEngine`, `DayCountCalculator`, `CashFlowScheduleGenerator`, and `DemandElasticityAnalyzer` hold no mutable state. Concurrent requests share immutable `Bond` and `MarketDataSnapshot` records with zero lock contention.
- **Bounded Batch Processing**: `POST /api/v1/pricing/batch` uses a bounded `ExecutorService` (fixed thread pool sized to `Runtime.getRuntime().availableProcessors()` and capped batch size) so burst traffic cannot exhaust JVM threads or DB connections.
- **Horizontal Scaling**: Because calculation state is never stored in-memory across requests, multiple stateless application instances can scale behind a load balancer against a shared PostgreSQL primary/read-replica topology.

---

## 4. Domain Analysis & Financial Conventions

### 4.1 Supported Scope
- **Bond Type**: Fixed-rate bullet bond (par or custom redemption value paid at maturity). Callable, putable, floating-rate, and amortizing structures are explicitly out of scope.
- **Coupon Frequencies**: `ANNUAL` (1/year), `SEMI_ANNUAL` (2/year), `QUARTERLY` (4/year).

### 4.2 Day-Count Conventions
1. **ACT/ACT ISDA**: Splits the accrual period across calendar year boundaries. For each year $y$ overlapped by $[d_1, d_2)$, adds $\frac{\text{days in } y}{\text{daysInYear}(y)}$ where $\text{daysInYear}(y) = 366$ if $y$ is a leap year, else $365$.
2. **ACT/360**: $\frac{\text{actualDays}(d_1, d_2)}{360}$.
3. **ACT/365F**: $\frac{\text{actualDays}(d_1, d_2)}{365}$ (fixed 365 denominator even in leap years).
4. **30/360 US (NASD)**:
   - Let $(Y_1, M_1, D_1)$ be start date and $(Y_2, M_2, D_2)$ be end date.
   - If $D_1 = 31$, set $D_1 = 30$.
   - If $D_2 = 31$ and $D_1 \ge 30$, set $D_2 = 30$.
   - (Feb EOM adjustment when EOM rule applies: if both dates are last day of February, $D_2 = 30$; if start date is last day of February, $D_1 = 30$).
   - $\text{DCF} = \frac{360(Y_2 - Y_1) + 30(M_2 - M_1) + (D_2 - D_1)}{360}$.

### 4.3 Schedule Generation & Business-Day Adjustment
- **Unadjusted vs. Adjusted Dates**: Accrual start/end dates remain **unadjusted** contractual dates for day-count and coupon accrual. Payment dates are **adjusted** using `BusinessDayAdjuster`.
- **Direction & Stubs**: Standard backward generation from `maturityDate` to `issueDate` by stepping `12 / frequency` months. If `issueDate` does not align with a regular period boundary, an explicit `StubType` (`SHORT_FIRST`, `LONG_FIRST`, `SHORT_FINAL`, `LONG_FINAL`) controls the irregular period.
- **End-of-Month (EOM) Rule**: When enabled and the anchor date is the last day of its month, generated unadjusted dates snap to the last day of each target month.
- **Business-Day Conventions**: `UNADJUSTED`, `FOLLOWING`, `MODIFIED_FOLLOWING` (roll forward unless crossing into the next month, in which case roll backward).
- **Holiday Calendar**: Configurable `HolidayCalendar` supporting `WEEKEND_ONLY` (explicitly documented as weekend-only, not a full market calendar) and `MARKET_HOLIDAYS` (weekend + explicit `Set<LocalDate>` of holidays).

### 4.4 Settlement-Date & Accrued Interest Treatment
- **Cash-Flow Inclusion**: A cash flow is included if and only if its adjusted `paymentDate > settlementDate`. Cash flows with `paymentDate <= settlementDate` are treated as already paid and excluded.
- **Accrued Interest**: Computed over `[currentPeriod.accrualStartDate, settlementDate]` using the bond's day-count convention:
  $$\text{Accrued Interest (Currency)} = \text{Face Value} \times \text{Annual Coupon Rate} \times \text{DCF}(\text{accrualStart}, \text{settlementDate})$$
  If `settlementDate` equals `issueDate` or a coupon accrual start date, accrued interest is `0`.

### 4.5 Discount Curve & Pricing Equations
- **Market Data Snapshot**: Immutable record with `snapshotId`, `currency`, `asOfDate`, `dataSource` (demo fixtures clearly labeled `[SYNTHETIC]`), `version`, and strictly ascending `(maturityDate, discountFactor)` nodes with `DF > 0`.
- **Stale / Missing Data Policy**: Requests fail fast with an explicit error if the snapshot currency mismatches the bond currency, if `asOfDate > settlementDate`, or if `settlementDate` or any future `paymentDate` falls outside `[minNodeDate, maxNodeDate]` (extrapolation is strictly rejected).
- **Linear Interpolation**: Deterministic `BigDecimal` linear interpolation of discount factors by exact day offset $t = \text{days}(\text{asOfDate}, d)$.
- **Valuation**:
  $$\text{RelativeDF}_i = \frac{\text{DF}(\text{asOf}, \text{paymentDate}_i)}{\text{DF}(\text{asOf}, \text{settlementDate})}$$
  $$\text{PV}_i = \text{CashFlow}_i \times \text{RelativeDF}_i$$
  $$\text{Dirty Value} = \sum_{i} \text{PV}_i$$
  $$\text{Dirty Price per 100} = \frac{\text{Dirty Value}}{\text{Face Value}} \times 100$$
  $$\text{Accrued Interest per 100} = \frac{\text{Accrued Interest}}{\text{Face Value}} \times 100$$
  $$\text{Clean Price per 100} = \text{Dirty Price per 100} - \text{Accrued Interest per 100}$$

### 4.6 Precision & Rounding Policy
- **No Floating-Point Arithmetic**: All financial math uses `BigDecimal` with `MathContext.DECIMAL128` (34 digits, `RoundingMode.HALF_EVEN`) for intermediate divisions and interpolations.
- **Final Rounding**: Monetary totals rounded to 4 decimal places (`HALF_EVEN`), prices per 100 rounded to 6 decimal places (`HALF_EVEN`), discount factors preserved at 10+ decimal places during interpolation.

### 4.7 Price Elasticity of Demand
- **Midpoint Arc Elasticity**:
  $$\%\Delta P = \frac{P_2 - P_1}{(P_1 + P_2)/2}, \quad \%\Delta Q = \frac{Q_2 - Q_1}{(Q_1 + Q_2)/2}, \quad E_d = \frac{\%\Delta Q}{\%\Delta P}$$
- **Validation**: Reject non-positive prices ($P_1 \le 0$ or $P_2 \le 0$) and negative quantities ($Q_1 < 0$ or $Q_2 < 0$). Handle zero price change ($P_2 = P_1$) and both-zero quantities ($Q_1 = Q_2 = 0$) explicitly as `UNDEFINED` with clear validation metadata. Kept strictly separate from bond duration/DV01.
