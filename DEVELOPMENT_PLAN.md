# Development Plan — Staged Engineering Roadmap

This project is executed in 8 controlled engineering stages, each gated by automated verification and a milestone GitHub push to `origin/main`.

| Stage | Milestone Commit | Scope & Key Deliverables | Acceptance Gate |
|---|---|---|---|
| **0** | `chore: initialize repository and Maven Wrapper for Java 21` | Environment audit (JDK 21, Maven Wrapper 3.9.9, Git, Docker, `gh`), public GitHub repo creation, initial push | JDK 21 + `./mvnw.cmd --version` + remote push verified (**DONE**) |
| **1** | `docs: add Yubi requirements and system architecture` | `REQUIREMENTS.md`, `ARCHITECTURE.md`, `DEVELOPMENT_PLAN.md`, `AI_ASSISTANCE_LOG.md` | Traceability and domain assumptions complete; pushed to `origin/main` (**CURRENT**) |
| **2** | `feat: implement bond domain model and validation` | Immutable Java 21 domain records/classes (`Bond`, `CouponPeriod`, `CashFlow`, `DiscountCurve`, `MarketDataSnapshot`, `PricingRequest`, `PricingResult`) + validation | Unit tests for valid/invalid bonds, dates, monetary values, frequencies |
| **3** | `feat: implement coupon schedules and day count engine` | `DayCountCalculator` (4 conventions), `BusinessDayAdjuster`, `HolidayCalendar`, `CashFlowScheduleGenerator`, `CouponCalculator` | Independent reference fixtures, leap-year, EOM, stub, settlement tests |
| **4** | `feat: implement market data and bond pricing engine` | `MarketDataProvider`, `DiscountCurve` linear `BigDecimal` interpolation, `AccruedInterestCalculator`, `BondPricingEngine` | 2+ manually traceable pricing cases, 10 pricing invariants verified |
| **5** | `feat: implement demand elasticity analysis` | `DemandElasticityAnalyzer` using midpoint arc elasticity, validation, and classification | Elastic, inelastic, unit-elastic, sign-reversal, and undefined case tests |
| **6** | `feat: add Spring Boot APIs and PostgreSQL persistence` | Spring Boot 3.x REST endpoints, OpenAPI, DTOs, Flyway migrations, JPA entities, bounded batch concurrency | Integration tests against PostgreSQL + API validation tests |
| **7** | `test: add financial invariants and performance benchmarks` | Adversarial tests, concurrency stress tests, JMH/reproducible benchmark harness, independent code review | Full test suite passing, actual benchmark metrics recorded, audit log updated |
| **8** | `build: add Docker deployment and final submission documentation` | `Dockerfile`, `compose.yaml`, startup sample pricing run, `README.md`, `SUBMISSION.md` (<= 800 words), `FINAL_AUDIT.md`, final freeze | `docker compose up --build` verified < 3 min; final SHA frozen & pushed |
