# Test report (6 Dec 2026)
- Backend: `mvn test` -> 67 tests, 0 failures (JUnit 5, Mockito, MockMvc integration on H2 in MySQL mode).
- Frontend: `npm test` -> 18 tests, 0 failures (Vitest + React Testing Library). `npm run build` succeeds.
- Production check (Railway: MySQL 8 + Spring Boot + static React build): Flyway migrations applied, `/actuator/health` UP,
  register, login, add holding and portfolio summary worked against real delayed Yahoo Finance prices.
  A real Chromium session logged in through the deployed UI over CORS; Overview, Risk Analysis, Portfolio, Sentiment and Scanner pages loaded with no console errors.
- Bugs found by real-data checks and fixed: day change showed 0% (float comparison, regression test added); GNews 1 request/second limit (throttle added);
  holdings with no sector were all "Unclassified" (built-in fallback map for common NSE large caps, tested; a sector typed by the user always wins).
## Known limitations
- Prices are delayed, from Yahoo's public endpoint (not an official API). Sector fallback covers only common large caps; others stay "Unclassified" unless entered.
- Outlook is a heuristic estimate, not a prediction. Sentiment is lexicon-based.
- GNews free plan: 1 request/second and a daily cap; one company query was seen failing intermittently (cause not diagnosed).
- No email/SMS alert delivery; alerts are in-app only.
