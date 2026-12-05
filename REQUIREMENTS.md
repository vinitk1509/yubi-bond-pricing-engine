# Requirements Traceability Matrix

**Project**: Yubi Bond Pricing Engine  
**Selected Problem**: Problem 1 – High-Precision Bond Pricing Engine  
**Candidate**: Vinit Kumar Arora (VIT Bhopal)  
**Source Documents**:
- `VIT X Yubi Assignment.pdf` (Assignment Guidelines & Protocol)
- `Software Engineer_VIT.pdf` (Job Description)

> **Status Policy**: A requirement is marked `VERIFIED` only after its implementation and automated verification tests have been executed and observed passing. Planned or unverified items remain `NOT_STARTED` or `IN_PROGRESS`.

---

## 1. Assignment Requirements (`VIT X Yubi Assignment.pdf`)

| Req ID | Source Reference | Requirement Description | Implementation Component | Verification Test / Artifact | Status |
|---|---|---|---|---|---|
| REQ-01 | Page 1, Problem 1 | Deterministic, high-precision bond pricing engine handling market data | `BondPricingEngine`, `MarketDataProvider`, `DiscountCurve` | `BondPricingEngineTest`, `PricingInvariantTest` | NOT_STARTED |
| REQ-02 | Page 1, Problem 1 | Complex term-sheet conventions (currency, face value, coupon rate, issue/maturity/settlement dates, redemption, frequency, business-day convention, holiday calendar, EOM, stubs) | `Bond`, `BusinessDayConvention`, `HolidayCalendar`, `StubType` | `BondValidationTest`, `CashFlowScheduleGeneratorTest` | NOT_STARTED |
| REQ-03 | Page 1, Problem 1 | Day-count fractions (`ACT/ACT ISDA`, `ACT/360`, `ACT/365F`, `30/360 US`) | `DayCountCalculator`, `DayCountConvention` | `DayCountCalculatorTest` (leap-year, boundary, reference fixtures) | NOT_STARTED |
| REQ-04 | Page 1, Problem 1 | Cash-flow schedules (annual, semi-annual, quarterly, regular/irregular periods, EOM, payment-date adjustment, principal redemption, settlement exclusion) | `CashFlowScheduleGenerator`, `BusinessDayAdjuster`, `CouponCalculator` | `CashFlowScheduleGeneratorTest` | NOT_STARTED |
| REQ-05 | Page 1, Problem 1 | Price elasticity of demand (midpoint arc elasticity, validation, interpretation, undefined cases) | `DemandElasticityAnalyzer` | `DemandElasticityAnalyzerTest` | NOT_STARTED |
| REQ-06 | Page 1, Protocol | Submission protocol: Candidate name, Roll number placeholder, Problem 1, Public GitHub URL, Frozen Git Commit SHA | `SUBMISSION.md`, `README.md` | GitHub remote & `git rev-parse HEAD` | IN_PROGRESS |
| REQ-07 | Page 2, Repo Standards | Prescribed repository structure (`README.md`, `SUBMISSION.md`, `Dockerfile`, `src/`, `tests/` or standard Maven `src/test/` + `tests/` mapping) | Repository root layout | Directory & build verification | IN_PROGRESS |
| REQ-08 | Page 2, Mandate 1 | One-command execution routine (`docker compose up --build`) completing end-to-end on sample evaluation data within 3 minutes | `Dockerfile`, `compose.yaml`, `README.md`, startup demo runner | Timed `docker compose up --build` run | NOT_STARTED |
| REQ-09 | Page 2, Mandate 2 | Strict dependency pinning (Maven Wrapper `3.9.9`, pinned Spring Boot `3.x`, pinned plugins, pinned Docker base images) | `pom.xml`, `.mvn/wrapper/maven-wrapper.properties`, `Dockerfile`, `compose.yaml` | Clean container build | IN_PROGRESS |
| REQ-10 | Page 2, Mandate 3 | Empirical proof via automated invariant verification (10 pricing invariants) | `PricingInvariantTest` | Maven test suite | NOT_STARTED |
| REQ-11 | Page 2, Mandate 4 | Dynamic & adversarial generalization (no hardcoded results or lookup tables; out-of-sample, invalid, stress inputs) | `BondPricingEngine`, `AdversarialPricingTest` | `AdversarialPricingTest`, `ConcurrencyPricingTest` | NOT_STARTED |
| REQ-12 | Page 2, Mandate 5 | Codebase freeze prior to Sunday, December 6, 2026, 5:00 PM IST | Git `main` branch | `git log -1` timestamp & SHA verification | IN_PROGRESS |
| REQ-13 | Page 3, Write-Up | `SUBMISSION.md` adhering to exact 8-section schema and strict 800-word maximum | `SUBMISSION.md` | Word-count check (`<= 800` words) | NOT_STARTED |
| REQ-14 | Page 3, Section 6 | Empirical benchmarks (single & batch latency p50/p95/p99, throughput, environment specs) | `PricingBenchmarkRunner` / JMH harness | Actual benchmark execution output | NOT_STARTED |
| REQ-15 | Page 3, Section 8 | Mandatory AI Assistance Audit Log with real AI tools and genuine bug diagnosis/fix if observed | `AI_ASSISTANCE_LOG.md`, `SUBMISSION.md` | Audit log review | IN_PROGRESS |

---

## 2. Engineering & Backend Requirements (Master Specification & JD)

| Req ID | Source | Requirement Description | Implementation Component | Verification | Status |
|---|---|---|---|---|---|
| ENG-01 | JD / Master | Java 21, OOP, immutable domain objects, `BigDecimal` precision, `java.time` API | `domain.*` package | Unit tests & `javac --release 21` | NOT_STARTED |
| ENG-02 | JD / Master | Spring Boot 3.x REST APIs with OpenAPI, validation, global exception handling, Actuator health | `api.*` package, `GlobalExceptionHandler` | `MockMvc` / Integration tests | NOT_STARTED |
| ENG-03 | JD / Master | PostgreSQL persistence with Flyway migrations, constraints, indexes, immutable snapshots | `persistence.*`, `db/migration/V*.sql` | PostgreSQL integration tests | NOT_STARTED |
| ENG-04 | JD / Master | Thread-safety, stateless calculation path, bounded batch concurrency | `BondPricingEngine`, `BatchPricingService` | `ConcurrencyPricingTest` | NOT_STARTED |
| ENG-05 | Master | 8 genuine staged GitHub milestone commits pushed to `origin/main` | Git history | `git log --oneline` & `git ls-remote` | IN_PROGRESS |
