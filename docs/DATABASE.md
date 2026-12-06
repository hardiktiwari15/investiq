# Database schema (MySQL, Flyway migration V1__init.sql)
users, portfolios (FK users), stock_holdings (FK portfolios), stock_transactions (FK portfolios), watchlists (FK users, unique user+symbol),
stock_prices (symbol, as_of index), market_news (query_key indexes), sentiment_records (FK market_news), price_alerts (FK users), notifications (FK users, ref_key dedupe).
All child tables cascade on delete. Schema is validated by Hibernate (ddl-auto=validate) at startup.
