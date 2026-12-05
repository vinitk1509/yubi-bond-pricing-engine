# AI Assistance Audit Log

**Project**: Yubi Bond Pricing Engine  
**Candidate**: Vinit Kumar Arora  

This log records all AI-assisted engineering activities, human verification steps, and genuine AI-generated defects discovered during development or independent review.

---

## 1. AI Tools & Utilities Utilized

| Tool / Platform | Role in Project | Scope of Assistance |
|---|---|---|
| ChatGPT | Requirements & architecture advisor | Assisted with initial requirements breakdown and architectural planning prior to implementation |
| Antigravity AI Coding Assistant | Implementation, testing & packaging | Assisted across Stages 0–8 with Java/Spring Boot implementation, Flyway SQL, JUnit 5 tests, and Docker configuration under human-directed milestone gates |

---

## 2. Stage-by-Stage Verification Record

- **Stage 0**: Verified Java 21 (`Temurin 21.0.13.1`), Maven Wrapper (`3.9.9`), Git identity (`vinitk1509`), Docker Engine (`29.2.0`), and GitHub repository (`vinitk1509/yubi-bond-pricing-engine`).
- **Stage 1**: Extracted requirements from `VIT X Yubi Assignment.pdf` and `Software Engineer_VIT.pdf` into `REQUIREMENTS.md` and `ARCHITECTURE.md`.
- **Stage 2**: Implemented immutable Java 21 domain records and validation; verified with 8 unit tests.
- **Stage 3**: Implemented `DayCountCalculator` (`ACT/ACT ISDA`, `ACT/360`, `ACT/365F`, `30/360 US`), `BusinessDayAdjuster`, `CashFlowScheduleGenerator`, and `CouponCalculator`; verified with 16 unit tests.
- **Stage 4**: Implemented `DiscountCurveInterpolator`, `AccruedInterestCalculator`, and `BondPricingEngine`; verified with 20 unit tests including 2 manually traceable pricing cases.
- **Stage 5**: Implemented `DemandElasticityAnalyzer` (midpoint arc elasticity); verified with 24 unit tests.
- **Stage 6**: Implemented Spring Boot 3.4.1 REST APIs, Flyway migrations, JPA entities, and PostgreSQL persistence; verified with `mvnw verify` (`24` unit + `3` PostgreSQL integration tests).
- **Stage 7**: Implemented `PricingInvariantTest`, `ConcurrencyPricingTest`, and `PricingBenchmarkRunner`; verified `27/27` unit/invariant/concurrency tests and recorded actual benchmark output.

---

## 3. Genuine AI-Generated Defects & Corrections

### Defect 1: Unverified Assumption on Windows Testcontainers Named-Pipe Detection (Stage 6)
- **What happened**: During Stage 6, the AI assistant generated `BondPricingApiIntegrationTest` using `@Testcontainers` (`org.testcontainers:postgresql:1.20.4`) assuming default Docker Desktop named-pipe auto-detection on Windows.
- **Failure observed**: Executing `mvnw test` failed with `IllegalStateException: Could not find a valid Docker environment` even though `docker info` confirmed Docker Engine `29.2.0` was running. Setting `DOCKER_HOST=npipe:////./pipe/dockerDesktopLinuxEngine` also failed with Testcontainers `1.20.4`'s Windows pipe client strategy.
- **Diagnosis**: Testcontainers `1.20.4` could not negotiate with Docker Desktop `29.2.0`'s Windows named-pipe endpoint in this environment, and coupling unit tests (`surefire`) to Testcontainers broke standalone `mvnw test`.
- **Fix**: Separated integration tests into Maven Failsafe (`BondPricingApiIT.java`) configured with `@DynamicPropertySource` targeting a real `postgres:16-alpine` container (`yubi-pg-test`), and removed the failing Testcontainers dependency from `pom.xml`.
- **Verification**: Ran `mvnw verify` against a live `postgres:16-alpine` container; all `24` unit tests and `3` end-to-end REST + Flyway + PostgreSQL integration tests passed (`BUILD SUCCESS`).
