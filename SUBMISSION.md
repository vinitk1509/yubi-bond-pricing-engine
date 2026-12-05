**Submission Header**: Problem 1 – High-Precision Bond Pricing Engine  
**Candidate Name**: Vinit Kumar Arora  
**Institution & Roll Identifier**: VIT Bhopal | [PLACEHOLDER — DO NOT INVENT]  
**GitHub Repository Link**: https://github.com/vinitk1509/yubi-bond-pricing-engine  
**Target Commit Hash**: See `git rev-parse HEAD` on `main` (codebase freeze: `865782c2cf3dca2494cf7d06aedde5cbdaaa7930` + Stage 8 Docker/docs commit)

## 1. Problem Definition
Construct a deterministic, high-throughput fixed-rate bond pricing engine in Java 21 that models complex term-sheet conventions, day-count fractions, cash-flow schedules, discount-curve valuation, and midpoint arc price elasticity of demand, backed by relational persistence and reproducible containerized execution.

## 2. Solution Approach with Use Case
A user registers a bond (`POST /api/v1/bonds`) or submits an inline term sheet to `POST /api/v1/pricing/price` (or `/batch`) with a settlement date and market-data snapshot ID. The engine generates unadjusted contractual accrual periods, adjusts payment dates via business-day rules and holiday calendars, excludes paid cash flows (`paymentDate <= settlementDate`), interpolates discount factors deterministically, computes dirty/clean prices per 100 and accrued interest, and persists an auditable result in PostgreSQL.

**Key Trade-Off**: Choosing a **modular monolith** over microservices eliminates RPC serialization overhead on the hot pricing path and guarantees single-transaction ACID persistence of `pricing_results` and `pricing_cash_flows`, while keeping `domain`, `engine`, and `elasticity` framework-agnostic.

## 3. User Interface Design
The service exposes a versioned JSON REST API documented via OpenAPI 3 / Swagger UI (`/swagger-ui.html`, `/v3/api-docs`) and Spring Boot Actuator (`/actuator/health`). No unnecessary frontend was added.

## 4. System Architecture & Technical Approach
- **Financial Math**: Pure `BigDecimal` arithmetic using `MathContext.DECIMAL128` (34 digits, `HALF_EVEN`) for intermediate calculations; `HALF_EVEN` rounding only at output boundaries (4 decimals monetary, 6 decimals per-100 prices).
- **Schedule & Day Count**: `CashFlowScheduleGenerator` steps backward/forward from the anchor date (preventing EOM drift) and separates unadjusted accrual dates from `BusinessDayAdjuster` payment dates. `DayCountCalculator` implements `ACT/ACT ISDA`, `ACT/360`, `ACT/365F`, and `30/360 US`.
- **Valuation**: $\text{PV}_i = \text{CF}_i \times \frac{\text{DF}(\text{asOf}, \text{payment}_i)}{\text{DF}(\text{asOf}, \text{settlement})}$. `DiscountCurveInterpolator` performs linear `BigDecimal` interpolation by exact day count and strictly rejects extrapolation.
- **Elasticity**: `DemandElasticityAnalyzer` implements midpoint arc elasticity $E_d = \frac{(Q_2-Q_1)/((Q_1+Q_2)/2)}{(P_2-P_1)/((P_1+P_2)/2)}$, kept strictly separate from fixed-income risk metrics.

## 5. Invariants, Concurrency & Edge Conditions
Ten core invariants are verified by `PricingInvariantTest` and `ConcurrencyPricingTest`: determinism, cash-flow ordering, single principal redemption, paid-flow exclusion, extrapolation rejection, positive discount factors, `Dirty = Clean + Accrued` parity within `2e-6`, rate monotonicity, rounding compliance, and zero cross-thread contamination (16 threads × 200 iterations = 3,200 concurrent pricings). Batch pricing uses a bounded `ThreadPoolExecutor` (`ArrayBlockingQueue`, `CallerRunsPolicy`). Edge cases tested include leap years, February EOM rollbacks, short/long stubs, zero price-change/quantity denominators in elasticity, and invalid Bean Validation payloads.

## 6. Empirical Benchmarks & Performance Metrics
Measured via `PricingBenchmarkRunner` (5,000-run warm-up; 10Y semi-annual bullet bond, 21 cash flows) on **Windows 11 (amd64), Eclipse Temurin Java 21.0.13.1, 12 CPUs, 3016 MB max heap**:
- **Single Pricing (20,000 runs)**: **17,141.7 pricings/sec** | **p50: 41.30 µs** | **p95: 97.40 µs** | **p99: 156.60 µs**.
- **Bounded Batch (200 × 100 = 20,000 pricings, 4 threads)**: **59,803.8 pricings/sec** | **Batch p50: 1.49 ms** | **p95: 2.87 ms** | **p99: 4.87 ms**.

## 7. Trade-Off Analysis & Scalability Limits
- **Precision vs. Speed**: `BigDecimal` (`DECIMAL128`) trades ~10× raw CPU speed vs. IEEE-754 `double` to eliminate binary floating-point rounding drift.
- **Linear DF Interpolation vs. Spline**: Deterministic linear DF interpolation guarantees positivity and zero overshoot at the cost of piecewise-linear forward rates.
- **10× Scale Bottleneck**: At 10× API throughput, synchronous per-request PostgreSQL writes (`pricing_results` + `pricing_cash_flows`) and HikariCP connection pool saturation become the primary bottleneck. Remediation: batch JDBC inserts, read-through caching of immutable `MarketDataSnapshot`s, and asynchronous audit persistence via an outbox/queue.

## 8. AI Assistance Audit Log (Mandatory)
- **Tools Used**: Antigravity AI Coding Assistant for staged documentation, Java/Spring Boot implementation, Flyway SQL, JUnit 5 tests, and Docker configuration; all outputs verified by compilation, automated tests, and manual trace fixtures.
- **Genuine AI-Generated Bug & Fix**: In Stage 6, the AI generated `BondPricingApiIntegrationTest` using `@Testcontainers` (`1.20.4`), assuming Windows Docker Desktop named-pipe auto-detection. Running `mvnw test` failed with `IllegalStateException: Could not find a valid Docker environment` on Docker Desktop `29.2.0` (even with `DOCKER_HOST=npipe:////./pipe/dockerDesktopLinuxEngine`). **Diagnosis**: Testcontainers `1.20.4` named-pipe strategy failed on this Docker Desktop version and coupled unit runs to Docker. **Fix**: Migrated integration tests to Maven Failsafe (`BondPricingApiIT`) with `@DynamicPropertySource` against a live `postgres:16-alpine` container; verified `24` unit + `3` PostgreSQL integration tests passing via `mvnw verify`.
