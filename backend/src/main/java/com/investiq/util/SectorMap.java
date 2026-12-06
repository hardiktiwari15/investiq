package com.investiq.util;

import java.util.Locale;
import java.util.Map;

/**
 * Fallback sector lookup for common NSE large caps, used only when the user did not enter a sector.
 * Static, approximate classification (broad sectors); a sector typed by the user always wins.
 */
public final class SectorMap {
    private SectorMap() {}

    private static final Map<String, String> MAP = Map.ofEntries(
        Map.entry("RELIANCE", "Energy"), Map.entry("ONGC", "Energy"), Map.entry("BPCL", "Energy"), Map.entry("IOC", "Energy"),
        Map.entry("COALINDIA", "Energy"), Map.entry("NTPC", "Power"), Map.entry("POWERGRID", "Power"), Map.entry("TATAPOWER", "Power"),
        Map.entry("ADANIPOWER", "Power"), Map.entry("ADANIGREEN", "Power"),
        Map.entry("TCS", "IT"), Map.entry("INFY", "IT"), Map.entry("WIPRO", "IT"), Map.entry("HCLTECH", "IT"),
        Map.entry("TECHM", "IT"), Map.entry("LTIM", "IT"), Map.entry("PERSISTENT", "IT"), Map.entry("COFORGE", "IT"),
        Map.entry("HDFCBANK", "Banking"), Map.entry("ICICIBANK", "Banking"), Map.entry("SBIN", "Banking"), Map.entry("AXISBANK", "Banking"),
        Map.entry("KOTAKBANK", "Banking"), Map.entry("INDUSINDBK", "Banking"), Map.entry("BANKBARODA", "Banking"), Map.entry("PNB", "Banking"),
        Map.entry("BAJFINANCE", "Financial Services"), Map.entry("BAJAJFINSV", "Financial Services"), Map.entry("HDFCLIFE", "Financial Services"),
        Map.entry("SBILIFE", "Financial Services"), Map.entry("LICI", "Financial Services"), Map.entry("JIOFIN", "Financial Services"),
        Map.entry("HINDUNILVR", "FMCG"), Map.entry("ITC", "FMCG"), Map.entry("NESTLEIND", "FMCG"), Map.entry("BRITANNIA", "FMCG"),
        Map.entry("DABUR", "FMCG"), Map.entry("TATACONSUM", "FMCG"),
        Map.entry("MARUTI", "Automobile"), Map.entry("TATAMOTORS", "Automobile"), Map.entry("M&M", "Automobile"), Map.entry("BAJAJ-AUTO", "Automobile"),
        Map.entry("EICHERMOT", "Automobile"), Map.entry("HEROMOTOCO", "Automobile"), Map.entry("TVSMOTOR", "Automobile"),
        Map.entry("SUNPHARMA", "Pharma"), Map.entry("DRREDDY", "Pharma"), Map.entry("CIPLA", "Pharma"), Map.entry("DIVISLAB", "Pharma"),
        Map.entry("APOLLOHOSP", "Healthcare"),
        Map.entry("TATASTEEL", "Metals"), Map.entry("JSWSTEEL", "Metals"), Map.entry("HINDALCO", "Metals"), Map.entry("VEDL", "Metals"),
        Map.entry("LT", "Infrastructure"), Map.entry("ADANIPORTS", "Infrastructure"), Map.entry("ULTRACEMCO", "Cement"), Map.entry("GRASIM", "Cement"),
        Map.entry("SHREECEM", "Cement"), Map.entry("BHARTIARTL", "Telecom"), Map.entry("TITAN", "Consumer Durables"),
        Map.entry("ASIANPAINT", "Consumer Durables"), Map.entry("DLF", "Real Estate"), Map.entry("ADANIENT", "Conglomerate"),
        Map.entry("ZOMATO", "Consumer Services"), Map.entry("ETERNAL", "Consumer Services"), Map.entry("TRENT", "Retail"), Map.entry("DMART", "Retail")
    );

    /** Returns the user's sector if set, else the built-in fallback, else null. */
    public static String resolve(String userSector, String symbol) {
        if (userSector != null && !userSector.isBlank()) return userSector;
        if (symbol == null) return null;
        String s = symbol.trim().toUpperCase(Locale.ROOT).replaceAll("\\.(NS|BO)$", "");
        return MAP.get(s);
    }
}
