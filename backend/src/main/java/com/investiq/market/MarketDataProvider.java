package com.investiq.market;

/** Abstraction over the external market data vendor so it can be swapped or mocked in tests. */
public interface MarketDataProvider {
    /** @param range e.g. "1y", "2y". Throws MarketDataException on any provider failure. */
    ChartData fetchChart(String providerSymbol, String range) throws MarketDataException;

    class MarketDataException extends Exception {
        private final boolean rateLimited;
        public MarketDataException(String msg, boolean rateLimited, Throwable cause) { super(msg, cause); this.rateLimited = rateLimited; }
        public MarketDataException(String msg, boolean rateLimited) { this(msg, rateLimited, null); }
        public boolean isRateLimited() { return rateLimited; }
    }
}
