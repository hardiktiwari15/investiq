# InvestIQ - Smart Portfolio Risk & Market Sentiment Analyzer
*Understand Your Investments. Measure Your Risk. Analyze the Market.*

Full-stack app: React + Tailwind + Recharts frontend, Java 21 / Spring Boot 3 / JWT backend, MySQL.

**GitHub URL:** https://github.com/hardiktiwari15/investiq  **Live URL:** https://frontend-production-859993d7.up.railway.app  **API health:** https://backend-production-8bb5e7b4.up.railway.app/actuator/health

## Features
Auth (register/login/JWT/BCrypt), portfolio CRUD, CSV import with preview and report, P/L and return calculations, dashboard with charts,
explainable risk score (concentration, sector, volatility, drawdown, beta), news sentiment (rule-based lexicon), market outlook scenarios,
technical scanner (RSI, SMA20/50 crossover, volume, 52-week range, 1M performance), watchlist, price/loss/news alerts.

## Data honesty
- Prices come from Yahoo Finance's public endpoint and are **delayed**; the UI never calls them live. If the provider fails, the last stored price is shown as "Last stored price", or "No price". Nothing is invented.
- News needs a GNews API key (`NEWS_API_KEY`). Without it the app says so and shows no news. On GNews's free plan articles arrive about 12 hours late and requests are limited to ~1/second (the backend spaces them out) and ~100/day, so news is cached for 30 minutes.
- Sentiment is an automated word-list method and can be wrong. Outlook and risk are estimates, not advice.
- Yahoo's public endpoint is unofficial and may change or rate-limit; swap `MarketDataProvider` for a licensed provider for production.

## Run locally
```bash
# DB
mysql -e "CREATE DATABASE investiq CHARACTER SET utf8mb4"
# backend (needs Java 21, Maven)
cd backend && export JWT_SECRET=<32+ chars> DB_USER=... DB_PASSWORD=... && mvn spring-boot:run
# frontend
cd frontend && cp .env.example .env && npm install && npm run dev
```
Tests: `cd backend && mvn test` and `cd frontend && npm test`.

## Environment variables
See `.env.example`. Secrets are never committed.

## API (all except auth require `Authorization: Bearer <token>`)
`POST /api/auth/register|login`, `GET|PUT /api/auth/me`, `GET /api/dashboard`, `GET /api/portfolio/summary`, `POST|PUT|DELETE /api/holdings[/{id}]`,
`POST /api/portfolio/import/preview|confirm`, `GET /api/portfolio/report.csv`, `GET /api/risk`, `GET /api/sentiment?q=&scope=`, `GET /api/outlook`,
`POST /api/scanner`, `GET|POST|DELETE /api/watchlist`, `GET|POST|DELETE /api/alerts`, `POST /api/alerts/evaluate`, `GET /api/notifications`, `GET /api/market/quote|history/{symbol}`.

## Docs
`docs/DATABASE.md`, `docs/RISK_METHODOLOGY.md`, `docs/OUTLOOK_METHODOLOGY.md`, `docs/TEST_REPORT.md`.

## Deployment
Frontend: Vercel (root `frontend`, env `VITE_API_URL`). Backend: Render/Railway using `backend/Dockerfile`, with `DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET, CORS_ORIGINS, NEWS_API_KEY`.
Render has no managed MySQL; use Railway MySQL, Aiven, or TiDB Cloud and point `DB_URL` at it.
