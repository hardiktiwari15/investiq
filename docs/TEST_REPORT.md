# Test report (6 Dec 2026, local run)
- Backend: `mvn test` -> 60 tests, 0 failures (JUnit 5, Mockito, MockMvc integration on H2 in MySQL mode).
- Frontend: `npm test` -> 17 tests, 0 failures (Vitest + React Testing Library). `npm run build` succeeds.
- Manual end-to-end: backend jar on MariaDB 10.11 (MySQL-compatible, NOT MySQL 8): Flyway migration applied, Hibernate validation passed,
  register/login, holdings, CSV preview+import, dashboard, risk, outlook, scanner verified against real delayed Yahoo Finance data.
- Bug found by real-data check and fixed: day change showed 0% due to float comparison (regression test added).
## Not verified
- Real MySQL 8 (only MariaDB), news provider with a real GNews key, any production deployment, browser/responsive visual check.
