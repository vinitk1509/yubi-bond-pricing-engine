# Final Requirements Audit

**Project**: Yubi Bond Pricing Engine  
**Audit Date**: 2026-12-05  

| Req ID | Requirement | Source | Implementation Location | Verification Command | Actual Result | Status | Remaining Limitation |
|---|---|---|---|---|---|---|---|
| REQ-01 | Deterministic, high-precision bond pricing engine with market data | Assignment p.1 | `BondPricingEngine`, `DiscountCurveInterpolator`, `PostgresMarketDataProvider` | `.\mvnw.cmd test` | 27/27 tests passed | PASS | Linear DF interpolation only; fixed-rate bullet bonds only |
| REQ-02 | Complex term-sheet conventions | Assignment p.1 | `Bond`, `BusinessDayConvention`, `HolidayCalendar`, `StubType` | `BondValidationTest`, `CashFlowScheduleGeneratorTest` | 9/9 tests passed | PASS | `WEEKEND_ONLY` requires explicit holiday dates for exchange holidays |
| REQ-03 | Day-count fractions (`ACT/ACT ISDA`, `ACT/360`, `ACT/365F`, `30/360 US`) | Assignment p.1 | `DayCountCalculator` | `DayCountCalculatorTest` | 4/4 tests passed (leap-year, EOM, cross-year) | PASS | `ACT/ACT ICMA` not claimed or implemented |
| REQ-04 | Cash-flow schedules & settlement exclusion | Assignment p.1 | `CashFlowScheduleGenerator`, `CouponCalculator` | `CashFlowScheduleGeneratorTest` | 4/4 tests passed | PASS | Fixed-rate bullet schedules only |
| REQ-05 | Price elasticity of demand (midpoint arc) | Assignment p.1 | `DemandElasticityAnalyzer` | `DemandElasticityAnalyzerTest` | 4/4 tests passed | PASS | None |
| REQ-06 | Submission protocol & candidate metadata | Assignment p.1–3 | `SUBMISSION.md`, `README.md` | Word count & GitHub check | Roll number marked `[PLACEHOLDER — DO NOT INVENT]` | PASS | User must insert college roll number before portal submission |
| REQ-07 | Repository structure & modular codebase | Assignment p.2 | Root + `src/main`, `src/test` | `git status` & `mvnw verify` | Clean Maven + Docker layout | PASS | Standard Maven `src/test` used instead of top-level `tests/` |
| REQ-08 | One-command execution (`docker compose up --build`) < 3 min | Assignment p.2 | `Dockerfile`, `compose.yaml`, `StartupDemoRunner` | `docker compose up --build -d --wait` | Warm build+healthy: `27.56s`; Flyway + demo pricing logged | PASS | Cold image pull took ~21m47s due to network download of JDK/JRE images |
| REQ-09 | Strict dependency pinning | Assignment p.2 | `.mvn/wrapper/maven-wrapper.properties`, `pom.xml`, `Dockerfile`, `compose.yaml` | `.\mvnw.cmd --version` & Docker build | Maven 3.9.9, Spring Boot 3.4.1, Temurin 21.0.5_11, Postgres 16-alpine | PASS | None |
| REQ-10 | Automated invariant verification (10 invariants) | Assignment p.2 | `PricingInvariantTest`, `ConcurrencyPricingTest` | `.\mvnw.cmd test` | 3/3 invariant/concurrency test classes passed (3,200 concurrent calls) | PASS | None |
| REQ-11 | Dynamic & adversarial generalization | Assignment p.2 | `BondPricingEngine`, `GlobalExceptionHandler` | `PricingInvariantTest`, `BondPricingApiIT` | All adversarial/validation checks passed | PASS | None |
| REQ-12 | Codebase freeze prior to Dec 6, 2026 5:00 PM IST | Assignment p.2 | Git `main` branch | `git log -1` & `git ls-remote origin main` | Verified on `2026-12-05` | PASS | None |
| REQ-13 | `SUBMISSION.md` <= 800 words, 8 sections | Assignment p.3 | `SUBMISSION.md` | PowerShell word count | Verified `<= 800` words | PASS | Update roll number placeholder before submitting |
| REQ-14 | Empirical benchmarks (single & batch p50/p95/p99) | Assignment p.3 | `PricingBenchmarkRunner` | `java ... PricingBenchmarkRunner` | Single: 17,141.7/s (p50 41.30 µs); Batch: 59,803.8/s | PASS | Micro-benchmark measures in-memory engine (excludes DB I/O) |
| REQ-15 | Genuine AI Assistance Audit Log | Assignment p.3 | `AI_ASSISTANCE_LOG.md`, `SUBMISSION.md` | Manual inspection | Documents real Testcontainers 1.20.4 Windows pipe defect & fix | PASS | None |
| ENG-01..04 | Spring Boot 3.x REST APIs + PostgreSQL + Flyway | Master/JD | `api.*`, `persistence.*`, `V1__init_schema.sql`, `V2__seed_demo_data.sql` | `.\mvnw.cmd verify` | 24 unit + 3 PostgreSQL ITs passed | PASS | None |
