# Yubi Bond Pricing Engine

**Yubi Engineering Campus Challenge — Problem 1: High-Precision Bond Pricing Engine**  
**Candidate**: Vinit Kumar Arora | **Institution**: VIT Bhopal  

---

## 1. Introduction

A deterministic, high-precision Java 21 / Spring Boot 3.4.1 modular monolithic backend for fixed-rate bullet bond valuation, cash-flow schedule generation, day-count fraction calculation, market-data discount curve interpolation, and midpoint arc price elasticity of demand analysis, backed by PostgreSQL and Flyway.

## 2. Problem Statement

Construct a deterministic, high-throughput bond pricing engine handling:
- Versioned market-data snapshots and discount curves.
- Complex term-sheet conventions (currency, face/redemption value, frequency, business-day conventions, holiday calendars, EOM, stubs).
- Day-count fractions (`ACT/ACT ISDA`, `ACT/360`, `ACT/365F`, `30/360 US`).
- Cash-flow schedules with settlement-date exclusion.
- Midpoint arc price elasticity of demand.

## 3. Architecture

See [ARCHITECTURE.md](ARCHITECTURE.md) for the full modular monolith diagram, request flow, concurrency model, and domain analysis.

- `domain`: Immutable Java 21 records (`Bond`, `CouponSchedule`, `CashFlow`, `DiscountCurve`, `MarketDataSnapshot`, `PricingResult`) with fail-fast validation.
- `engine`: Stateless `BigDecimal` financial calculators (`DayCountCalculator`, `BusinessDayAdjuster`, `CashFlowScheduleGenerator`, `CouponCalculator`, `AccruedInterestCalculator`, `BondPricingEngine`).
- `marketdata`: `MarketDataProvider` port and deterministic linear `DiscountCurveInterpolator`.
- `elasticity`: Independent `DemandElasticityAnalyzer` using midpoint arc elasticity.
- `persistence`: JPA entities, repositories, and Flyway SQL migrations (`V1__init_schema.sql`, `V2__seed_demo_data.sql`).
- `api`: Versioned REST controllers, Jakarta Bean Validation DTOs, `GlobalExceptionHandler`, `RequestLoggingFilter`, and OpenAPI/Swagger UI.

## 4. Technology Stack (Pinned)

- **Java**: Eclipse Temurin JDK 21 (`21.0.13.1`, `--release 21`)
- **Build**: Maven Wrapper `3.3.2` / Apache Maven `3.9.9`
- **Framework**: Spring Boot `3.4.1` (Web, Data JPA, Validation, Actuator)
- **Database**: PostgreSQL `16-alpine` + Flyway (`flyway-core`, `flyway-database-postgresql`)
- **API Docs**: `springdoc-openapi-starter-webmvc-ui` `2.7.0`
- **Containers**: `eclipse-temurin:21.0.5_11-jdk-alpine`, `eclipse-temurin:21.0.5_11-jre-alpine`, `postgres:16-alpine`

## 5. Financial Assumptions

- **Instrument Scope**: Fixed-rate bullet bonds only (callable, putable, floating-rate, and amortizing structures are out of scope).
- **Arithmetic**: Pure `BigDecimal` with `MathContext.DECIMAL128` (34 digits, `RoundingMode.HALF_EVEN`) for intermediate math; `HALF_EVEN` rounding at output boundaries (4 decimals monetary, 6 decimals per-100 prices).
- **Market Data**: Demo curves are synthetic and explicitly labeled `[SYNTHETIC]`. Snapshot `asOfDate <= settlementDate` is enforced; curve extrapolation outside `[minNodeDate, maxNodeDate]` is rejected.
- **Settlement Rule**: Cash flows with adjusted `paymentDate <= settlementDate` are excluded as already paid. Accrued interest accrues from the current period's unadjusted `accrualStartDate` to `settlementDate`.

## 6. Supported Term-Sheet Conventions

- **Frequencies**: `ANNUAL` (1/yr), `SEMI_ANNUAL` (2/yr), `QUARTERLY` (4/yr)
- **Business-Day Conventions**: `UNADJUSTED`, `FOLLOWING`, `MODIFIED_FOLLOWING`
- **Holiday Calendars**: `WEEKEND_ONLY` (explicitly weekend-only, not a full market calendar) and custom `Set<LocalDate>` market holiday calendars
- **Stubs & EOM**: `NONE`, `SHORT_FIRST`, `LONG_FIRST`, `SHORT_FINAL`, `LONG_FINAL`, plus End-of-Month (`endOfMonth`) snapping

## 7. Supported Day-Count Conventions

- `ACT_ACT_ISDA` (splits across calendar year boundaries; 366 in leap years, 365 otherwise)
- `ACT_360`
- `ACT_365F`
- `THIRTY_360_US` (NASD 30/360 with optional February EOM rule)

## 8. Pricing Equations

$$\text{RelativeDF}_i = \frac{\text{DF}(\text{asOf}, \text{paymentDate}_i)}{\text{DF}(\text{asOf}, \text{settlementDate})}, \quad \text{PV}_i = \text{CF}_i \times \text{RelativeDF}_i$$
$$\text{Dirty Value} = \sum_i \text{PV}_i, \quad \text{Dirty per 100} = \frac{\text{Dirty Value}}{\text{Face Value}} \times 100$$
$$\text{Accrued per 100} = \frac{\text{Face} \times \text{Rate} \times \text{DCF}(\text{accrualStart}, \text{settlement})}{\text{Face Value}} \times 100, \quad \text{Clean per 100} = \text{Dirty per 100} - \text{Accrued per 100}$$

## 9. API Endpoints

- `POST /api/v1/pricing/price` — Price a single bond (inline or by `bondId`)
- `POST /api/v1/pricing/batch` — Bounded concurrent batch pricing (max 500 items)
- `GET /api/v1/pricing/{pricingId}` — Retrieve persisted pricing audit result & cash flows
- `POST /api/v1/bonds` — Register a validated bond
- `GET /api/v1/bonds/{bondId}` — Retrieve a bond term sheet
- `GET /api/v1/market-data/curves/{curveId}` — Retrieve an immutable market-data snapshot
- `POST /api/v1/analytics/elasticity` — Midpoint arc price elasticity of demand
- `GET /actuator/health` — Service & PostgreSQL health check
- `GET /swagger-ui.html` — OpenAPI documentation

## 10. Sample Requests and Responses

```bash
curl -s -X POST http://localhost:8080/api/v1/pricing/price \
  -H "Content-Type: application/json" \
  -d '{"bondId":"YUBI-DEMO-INR-2028","settlementDate":"2025-06-15","snapshotId":"SYNTH-INR-2025-06-01"}'
```

## 11. Database Design

Flyway-managed PostgreSQL schema (`V1__init_schema.sql`, `V2__seed_demo_data.sql`):
- `bonds`, `market_data_snapshots`, `discount_curve_nodes`, `pricing_results`, `pricing_cash_flows` with `CHECK` constraints, foreign keys, and indexes on `(snapshot_id, maturity_date)` and `(bond_id, settlement_date)`.

## 12. Testing Instructions

```powershell
# Unit, invariant, and concurrency tests (27 tests)
.\mvnw.cmd test

# Full verification including PostgreSQL integration tests (requires PostgreSQL on localhost:55432 or SPRING_DATASOURCE_URL)
.\mvnw.cmd verify
```

## 13. Benchmark Methodology and Actual Results

Run `com.yubi.bondpricing.benchmark.PricingBenchmarkRunner` (5,000-run JIT warm-up, 20,000 measured single runs + 200×100 bounded-batch runs on a 10Y semi-annual bond, 21 cash flows):
- **Environment**: Windows 11 (amd64), Java 21.0.13.1 (OpenJDK 64-Bit Server VM), 12 CPUs, Max Heap 3016.0 MB
- **Single Pricing**: **17,141.7 pricings/sec** | **p50 = 41.30 µs** | **p95 = 97.40 µs** | **p99 = 156.60 µs**
- **Batch Pricing (4 threads)**: **59,803.8 pricings/sec** | **Batch p50 = 1.49 ms** | **p95 = 2.87 ms** | **p99 = 4.87 ms**

## 14. Docker Execution (One-Command Routine)

```bash
docker compose up --build
```
PostgreSQL starts and becomes healthy, Flyway applies schema and synthetic seed data, the Spring Boot app starts, and `StartupDemoRunner` executes and logs a sample pricing result (`warm startup: 27.56s`, well under 3 minutes; initial cold image pull depends on network speed).

## 15. Limitations

- Only fixed-rate bullet bonds are supported (no embedded options, floating coupons, or amortization).
- `WEEKEND_ONLY` calendar does not include exchange-specific holidays unless explicitly supplied via `holidayDates`.
- `DiscountCurveInterpolator` uses linear discount-factor interpolation rather than log-linear or cubic-spline zero-rate interpolation.
