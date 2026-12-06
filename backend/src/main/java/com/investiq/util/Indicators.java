package com.investiq.util;

import java.util.ArrayList;
import java.util.List;

/** Documented statistical/technical formulas used by the risk, outlook and scanner engines. */
public final class Indicators {
    private Indicators() {}
    public static final int TRADING_DAYS = 252;

    /** Simple moving average of the last n values; null if not enough data. */
    public static Double sma(List<Double> v, int n) {
        if (v.size() < n) return null;
        double s = 0;
        for (int i = v.size() - n; i < v.size(); i++) s += v.get(i);
        return s / n;
    }

    /** SMA ending `offset` bars before the last bar. */
    public static Double smaAt(List<Double> v, int n, int offset) {
        int end = v.size() - offset;
        if (end < n) return null;
        return sma(v.subList(0, end), n);
    }

    /** Wilder's RSI (period n). Needs at least n+1 closes. */
    public static Double rsi(List<Double> closes, int n) {
        if (closes.size() < n + 1) return null;
        double gain = 0, loss = 0;
        for (int i = 1; i <= n; i++) {
            double d = closes.get(i) - closes.get(i - 1);
            if (d >= 0) gain += d; else loss -= d;
        }
        gain /= n; loss /= n;
        for (int i = n + 1; i < closes.size(); i++) {
            double d = closes.get(i) - closes.get(i - 1);
            gain = (gain * (n - 1) + Math.max(d, 0)) / n;
            loss = (loss * (n - 1) + Math.max(-d, 0)) / n;
        }
        if (loss == 0) return gain == 0 ? 50.0 : 100.0;
        double rs = gain / loss;
        return 100 - 100 / (1 + rs);
    }

    /** Simple daily returns r_t = P_t / P_{t-1} - 1. */
    public static List<Double> returns(List<Double> closes) {
        List<Double> r = new ArrayList<>();
        for (int i = 1; i < closes.size(); i++) {
            if (closes.get(i - 1) != 0) r.add(closes.get(i) / closes.get(i - 1) - 1);
        }
        return r;
    }

    public static double mean(List<Double> v) {
        return v.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    /** Sample standard deviation. */
    public static double stdev(List<Double> v) {
        if (v.size() < 2) return 0;
        double m = mean(v), s = 0;
        for (double x : v) s += (x - m) * (x - m);
        return Math.sqrt(s / (v.size() - 1));
    }

    /** Annualised volatility = stdev(daily returns) * sqrt(252). */
    public static double annualVolatility(List<Double> dailyReturns) {
        return stdev(dailyReturns) * Math.sqrt(TRADING_DAYS);
    }

    /** Maximum peak-to-trough decline of a price series, as a positive fraction (0.25 = 25%). */
    public static double maxDrawdown(List<Double> series) {
        double peak = Double.NEGATIVE_INFINITY, mdd = 0;
        for (double p : series) {
            peak = Math.max(peak, p);
            if (peak > 0) mdd = Math.max(mdd, (peak - p) / peak);
        }
        return mdd;
    }

    public static double covariance(List<Double> a, List<Double> b) {
        int n = Math.min(a.size(), b.size());
        if (n < 2) return 0;
        double ma = mean(a.subList(0, n)), mb = mean(b.subList(0, n)), s = 0;
        for (int i = 0; i < n; i++) s += (a.get(i) - ma) * (b.get(i) - mb);
        return s / (n - 1);
    }

    /** Beta = cov(asset, market) / var(market). Null when the market series is flat/too short. */
    public static Double beta(List<Double> asset, List<Double> market) {
        int n = Math.min(asset.size(), market.size());
        if (n < 30) return null;
        List<Double> a = asset.subList(0, n), m = market.subList(0, n);
        double var = covariance(m, m);
        return var == 0 ? null : covariance(a, m) / var;
    }

    /** Turns returns into a cumulative index starting at 100. */
    public static List<Double> cumulative(List<Double> returns) {
        List<Double> out = new ArrayList<>();
        double v = 100;
        out.add(v);
        for (double r : returns) { v *= (1 + r); out.add(v); }
        return out;
    }
}
