package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.market.ChartData;
import com.investiq.market.MarketDataService;
import com.investiq.repository.WatchlistRepository;
import com.investiq.util.Indicators;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

@Service
public class ScannerService {
    public static final List<String> DEFAULT_UNIVERSE = List.of("RELIANCE", "TCS", "HDFCBANK", "INFY", "ICICIBANK", "ITC",
            "SBIN", "BHARTIARTL", "LT", "HINDUNILVR", "KOTAKBANK", "AXISBANK", "MARUTI", "SUNPHARMA", "TATAMOTORS");
    private static final int MAX_SYMBOLS = 30;

    private final MarketDataService market;
    private final PortfolioService portfolio;
    private final WatchlistRepository watchlist;

    public ScannerService(MarketDataService market, PortfolioService portfolio, WatchlistRepository watchlist) {
        this.market = market; this.portfolio = portfolio; this.watchlist = watchlist;
    }

    public ScannerResponse scan(Long userId, ScannerRequest req) {
        String universe;
        List<String> symbols;
        if (req.symbols() != null && !req.symbols().isEmpty()) {
            symbols = req.symbols().stream().filter(s -> s != null && !s.isBlank()).map(s -> s.trim().toUpperCase(Locale.ROOT)).distinct().toList();
            universe = "Custom symbols";
        } else {
            Set<String> mine = new LinkedHashSet<>();
            portfolio.holdingsOf(userId).forEach(h -> mine.add(h.getSymbol()));
            watchlist.findByUserIdOrderByCreatedAtDesc(userId).forEach(w -> mine.add(w.getSymbol()));
            if (mine.isEmpty()) { symbols = DEFAULT_UNIVERSE; universe = "Sample of NIFTY large caps (add holdings or a watchlist to scan your own stocks)"; }
            else { symbols = new ArrayList<>(mine); universe = "Your holdings and watchlist"; }
        }
        symbols = symbols.stream().limit(MAX_SYMBOLS).toList();
        Queue<String> failed = new ConcurrentLinkedQueue<>();
        List<ScannerRow> rows = symbols.parallelStream().map(s -> {
            Optional<ChartData> c = market.chart(s);
            if (c.isEmpty()) { failed.add(s); return null; }
            return row(s, c.get());
        }).filter(Objects::nonNull).filter(r -> matches(r, req)).sorted(Comparator.comparing(ScannerRow::symbol)).collect(Collectors.toList());
        return new ScannerResponse(rows, universe, new ArrayList<>(failed));
    }

    static ScannerRow row(String symbol, ChartData d) {
        List<Candle> cs = d.candles();
        List<Double> closes = cs.stream().map(Candle::close).toList();
        double price = d.lastPrice();
        Double sma20 = Indicators.sma(closes, 20), sma50 = Indicators.sma(closes, 50);
        Double sma20p = Indicators.smaAt(closes, 20, 5), sma50p = Indicators.smaAt(closes, 50, 5);
        String cross = null;
        if (sma20 != null && sma50 != null && sma20p != null && sma50p != null) {
            if (sma20 > sma50 && sma20p <= sma50p) cross = "GOLDEN";
            else if (sma20 < sma50 && sma20p >= sma50p) cross = "DEATH";
        }
        Double volRatio = null;
        if (cs.size() >= 21) {
            double avg = cs.subList(cs.size() - 21, cs.size() - 1).stream().mapToLong(Candle::volume).average().orElse(0);
            if (avg > 0) volRatio = cs.get(cs.size() - 1).volume() / avg;
        }
        int from = Math.max(0, cs.size() - 252);
        double hi = cs.subList(from, cs.size()).stream().mapToDouble(Candle::high).max().orElse(price);
        double lo = cs.subList(from, cs.size()).stream().mapToDouble(Candle::low).min().orElse(price);
        Double perf = closes.size() > 21 ? (price / closes.get(closes.size() - 22) - 1) * 100 : null;
        return new ScannerRow(symbol, r2(price), r2(Indicators.rsi(closes, 14)), r2(sma20), r2(sma50), cross, r2(volRatio),
                r2((price / hi - 1) * 100), r2((price / lo - 1) * 100), r2(perf), d.lastPriceTime());
    }

    static boolean matches(ScannerRow r, ScannerRequest q) {
        if (q.rsiMin() != null && (r.rsi14() == null || r.rsi14() < q.rsiMin())) return false;
        if (q.rsiMax() != null && (r.rsi14() == null || r.rsi14() > q.rsiMax())) return false;
        if (q.crossover() != null && !q.crossover().isBlank() && !q.crossover().equalsIgnoreCase(r.crossover())) return false;
        if (q.volumeRatioMin() != null && (r.volumeRatio() == null || r.volumeRatio() < q.volumeRatioMin())) return false;
        if (q.within52wHighPct() != null && Math.abs(r.pctFrom52wHigh()) > q.within52wHighPct()) return false;
        if (q.within52wLowPct() != null && r.pctFrom52wLow() > q.within52wLowPct()) return false;
        if (q.perf1mMin() != null && (r.perf1mPct() == null || r.perf1mPct() < q.perf1mMin())) return false;
        if (q.perf1mMax() != null && (r.perf1mPct() == null || r.perf1mPct() > q.perf1mMax())) return false;
        return true;
    }

    private static Double r2(Double v) { return v == null ? null : Math.round(v * 100.0) / 100.0; }
    private static double r2(double v) { return Math.round(v * 100.0) / 100.0; }
}
