CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(190) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  full_name VARCHAR(120) NOT NULL,
  loss_alert_threshold_pct DECIMAL(6,2) NOT NULL DEFAULT 10.00,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE portfolios (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(120) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_portfolios_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_portfolios_user ON portfolios(user_id);

CREATE TABLE stock_holdings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  portfolio_id BIGINT NOT NULL,
  symbol VARCHAR(30) NOT NULL,
  company_name VARCHAR(160),
  quantity DECIMAL(19,4) NOT NULL,
  avg_buy_price DECIMAL(19,4) NOT NULL,
  purchase_date DATE NOT NULL,
  sector VARCHAR(80),
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_holdings_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE
);
CREATE INDEX idx_holdings_portfolio ON stock_holdings(portfolio_id);
CREATE INDEX idx_holdings_symbol ON stock_holdings(symbol);

CREATE TABLE stock_transactions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  portfolio_id BIGINT NOT NULL,
  symbol VARCHAR(30) NOT NULL,
  type VARCHAR(10) NOT NULL,
  quantity DECIMAL(19,4) NOT NULL,
  price DECIMAL(19,4) NOT NULL,
  tx_date DATE NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_tx_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE
);
CREATE INDEX idx_tx_portfolio ON stock_transactions(portfolio_id);

CREATE TABLE watchlists (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  symbol VARCHAR(30) NOT NULL,
  company_name VARCHAR(160),
  target_price DECIMAL(19,4),
  target_notified BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_watchlists_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT uq_watchlist_user_symbol UNIQUE (user_id, symbol)
);

CREATE TABLE stock_prices (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  symbol VARCHAR(30) NOT NULL,
  price DECIMAL(19,4) NOT NULL,
  previous_close DECIMAL(19,4),
  volume BIGINT,
  currency VARCHAR(10),
  as_of DATETIME(6) NOT NULL,
  fetched_at DATETIME(6) NOT NULL,
  source VARCHAR(40) NOT NULL
);
CREATE INDEX idx_prices_symbol_asof ON stock_prices(symbol, as_of);

CREATE TABLE market_news (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  query_key VARCHAR(120) NOT NULL,
  title VARCHAR(500) NOT NULL,
  description TEXT,
  source VARCHAR(160),
  url VARCHAR(700) NOT NULL,
  published_at DATETIME(6) NOT NULL,
  fetched_at DATETIME(6) NOT NULL
);
CREATE INDEX idx_news_query_pub ON market_news(query_key, published_at);
CREATE INDEX idx_news_fetched ON market_news(query_key, fetched_at);

CREATE TABLE sentiment_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  news_id BIGINT NOT NULL,
  label VARCHAR(10) NOT NULL,
  score DECIMAL(6,3) NOT NULL,
  method VARCHAR(60) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_sentiment_news FOREIGN KEY (news_id) REFERENCES market_news(id) ON DELETE CASCADE
);
CREATE INDEX idx_sentiment_news ON sentiment_records(news_id);

CREATE TABLE price_alerts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  symbol VARCHAR(30) NOT NULL,
  target_price DECIMAL(19,4) NOT NULL,
  direction VARCHAR(10) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  triggered_at DATETIME(6),
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_alerts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_alerts_user ON price_alerts(user_id);
CREATE INDEX idx_alerts_active ON price_alerts(active);

CREATE TABLE notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  type VARCHAR(30) NOT NULL,
  message VARCHAR(500) NOT NULL,
  ref_key VARCHAR(190),
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_notifications_user ON notifications(user_id, created_at);
CREATE INDEX idx_notifications_ref ON notifications(user_id, ref_key);
