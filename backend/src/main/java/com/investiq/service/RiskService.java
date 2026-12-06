package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.market.MarketDataService;
import com.investiq.util.Indicators;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Explainable portfolio risk engine. Score (0-100, higher = riskier) is a weighted sum of four components:
 *
 *   Stock concentration (30%)  = 100 * (10 - min(effN,10)) / 9,   effN = 1 / sum(w_i^2)  (inverse Herfindahl)
 *   Sector concentration (20%) = 100 * (6 - min(effS,6)) / 5,     effS = 1 / sum(sectorWeight^2)
 *   Volatility (30%)           = min(100, annualisedPortfolioVol / 40% * 100)
 *   Max drawdown (20%)         = min(100, portfolioMaxDrawdown / 40% * 100)
 *
 * Volatility and drawdown come from 1 year of daily closes of the weighted (constant-weight) portfolio.
 * Categories: score &lt; 35 Low, &lt; 65 Moderate, otherwise High. The thresholds are policy choices, documented
 * in docs/RISK_METHODOLOGY.md, not market-derived constants.
 */
@Service
public class RiskService {
    public static final double W_STOCK = 0.30, W_SECTOR = 0.20, W_VOL = 0.30, W_DD = 0.20;

    public record Position(String symbol, String sector, double value) {}

    private final PortfolioService portfolio;
    private final MarketDataService market;

    public RiskService(PortfolioService portfolio, MarketDataService market) {
        this.portfolio = portfolio; this.market = market;
    }

    public RiskReport analyze(Long userId) {
        PortfolioSummary s = portfolio.summary(userId);
        List<String> notes = new ArrayList<>();
        List<Position> positions = new ArrayList<>();
        for (HoldingView h : s.holdings()) {
            BigDecimal v = h.currentValue() != null ? h.currentValue() : h.invested();
            if (h.currentValue() == null) notes.add(h.symbol() + ": no price available, weight based on invested amount");
            positions.add(new Position(h.symbol(), h.sector(), v.doubleValue()));
        }
        Map<String, List<Candle>> history = new HashMap<>();
        for (String sym : positions.stream().map(Position::symbol).distinct().toList()) {
            market.chart(sym).ifPresentOrElse(c -> history.put(sym, c.candles()),
                    () -> notes.add(sym + ": price history unavailable, excluded from volatility and drawdown"));
        }
        List<Candle> bench = market.chart(MarketDataService.BENCHMARK).map(c -> c.candles()).orElse(null);
        if (bench == null) notes.add("Benchmark (NIFTY 50) history unavailable, beta not computed");
        return compute(positions, history, bench, notes);
    }

    public static RiskReport compute(List<Position> raw, Map<String, List<Candle>> history, List<Candle> benchmark, List<String> notes) {
        notes = new ArrayList<>(notes);
        if (raw.isEmpty()) {
            return new RiskReport(null, "No data", null, null, null, null, List.of(), List.of(), Map.of(),
                    List.of("Add holdings to see your risk analysis."), notes, LocalDateTime.now(ZoneOffset.UTC));
        }
        // merge duplicate symbols
        Map<String, double[]> val = new LinkedHashMap<>();
        Map<String, String> sector = new HashMap<>();
        for (Position p : raw) {
            val.merge(p.symbol(), new double[]{p.value()}, (a, b) -> new double[]{a[0] + b[0]});
            if (p.sector() != null && !p.sector().isBlank()) sector.putIfAbsent(p.symbol(), p.sector());
        }
        double total = val.values().stream().mapToDouble(a -> a[0]).sum();
        Map<String, Double> w = new LinkedHashMap<>();
        val.forEach((k, v) -> w.put(k, total > 0 ? v[0] / total : 1.0 / val.size()));

        // 1) stock concentration
        double hhi = w.values().stream().mapToDouble(x -> x * x).sum();
        double effN = 1 / hhi;
        double stockScore = clamp(100 * (10 - Math.min(effN, 10)) / 9);

        // 2) sector concentration
        Map<String, Double> sectorW = new TreeMap<>();
        w.forEach((sym, wt) -> sectorW.merge(sector.getOrDefault(sym, "Unclassified"), wt, Double::sum));
        double sHhi = sectorW.values().stream().mapToDouble(x -> x * x).sum();
        double effS = 1 / sHhi;
        double sectorScore = clamp(100 * (6 - Math.min(effS, 6)) / 5);
        if (sectorW.containsKey("Unclassified")) notes.add("Some holdings have no sector; they are grouped as 'Unclassified' (treated as one sector).");

        // 3 & 4) volatility and drawdown on aligned history
        List<String> included = w.keySet().stream().filter(k -> history.containsKey(k) && history.get(k).size() >= 60).toList();
        Double pVol = null, pMdd = null, pBeta = null;
        Map<String, Double> contribution = new HashMap<>();
        Map<String, List<Double>> stockReturnsAligned = new HashMap<>();
        if (!included.isEmpty()) {
            List<LocalDate> dates = commonDates(included, history, benchmark, notes);
            if (dates.size() >= 30) {
                double wSum = included.stream().mapToDouble(w::get).sum();
                Map<String, List<Double>> rets = new HashMap<>();
                for (String s : included) rets.put(s, Indicators.returns(closesOn(history.get(s), dates)));
                int n = dates.size() - 1;
                List<Double> rp = new ArrayList<>();
                for (int t = 0; t < n; t++) {
                    double r = 0;
                    for (String s : included) r += (w.get(s) / wSum) * rets.get(s).get(t);
                    rp.add(r);
                }
                pVol = Indicators.annualVolatility(rp);
                pMdd = Indicators.maxDrawdown(Indicators.cumulative(rp));
                double varP = Indicators.covariance(rp, rp);
                for (String s : included) {
                    if (varP > 0) contribution.put(s, (w.get(s) / wSum) * Indicators.covariance(rets.get(s), rp) / varP * 100);
                }
                stockReturnsAligned = rets;
                if (benchmark != null) {
                    List<Double> rm = Indicators.returns(closesOn(benchmark, dates));
                    if (rm.size() == rp.size()) pBeta = Indicators.beta(rp, rm);
                }
                if (included.size() < w.size()) notes.add("Volatility/drawdown use only the " + included.size() + " holdings that have price history.");
            } else {
                notes.add("Fewer than 30 overlapping trading days across holdings; volatility and drawdown not computed.");
            }
        }

        // components
        List<RiskComponent> comps = new ArrayList<>();
        comps.add(new RiskComponent("Stock concentration", effN, String.format("%.1f effective stocks", effN), stockScore, W_STOCK,
                String.format("Holdings behave like %.1f equally-sized stocks (1 / sum of squared weights). Ten or more scores 0; one stock scores 100.", effN)));
        comps.add(new RiskComponent("Sector concentration", effS, String.format("%.1f effective sectors", effS), sectorScore, W_SECTOR,
                String.format("Exposure is spread like %.1f equal sectors. Six or more scores 0; a single sector scores 100.", effS)));
        double used = W_STOCK + W_SECTOR;
        double weighted = W_STOCK * stockScore + W_SECTOR * sectorScore;
        if (pVol != null) {
            double volScore = clamp(pVol / 0.40 * 100), ddScore = clamp(pMdd / 0.40 * 100);
            comps.add(new RiskComponent("Volatility", pVol * 100, String.format("%.1f%% annualised", pVol * 100), volScore, W_VOL,
                    "Annualised standard deviation of daily portfolio returns over the last year. 40% or more scores 100."));
            comps.add(new RiskComponent("Maximum drawdown", pMdd * 100, String.format("%.1f%% peak-to-trough", pMdd * 100), ddScore, W_DD,
                    "Largest fall from a peak in the weighted portfolio over the last year. 40% or more scores 100."));
            used += W_VOL + W_DD;
            weighted += W_VOL * volScore + W_DD * ddScore;
        } else {
            notes.add("Score is based on concentration only because price history was unavailable.");
        }
        int score = (int) Math.round(clamp(weighted / used));
        String category = score < 35 ? "Low Risk" : score < 65 ? "Moderate Risk" : "High Risk";

        // per stock rows
        List<StockRisk> stocks = new ArrayList<>();
        for (String s : w.keySet()) {
            Double vol = null, mdd = null, beta = null;
            List<Candle> h = history.get(s);
            if (h != null && h.size() >= 60) {
                List<Double> closes = h.stream().map(Candle::close).toList();
                vol = Indicators.annualVolatility(Indicators.returns(closes)) * 100;
                mdd = Indicators.maxDrawdown(closes) * 100;
                if (benchmark != null) {
                    List<LocalDate> d = commonDates(List.of(s), history, benchmark, new ArrayList<>());
                    if (d.size() >= 31) {
                        beta = Indicators.beta(Indicators.returns(closesOn(h, d)), Indicators.returns(closesOn(benchmark, d)));
                    }
                }
            }
            String level = vol == null ? "Unknown" : vol < 25 ? "Low" : vol < 40 ? "Moderate" : "High";
            stocks.add(new StockRisk(s, sector.getOrDefault(s, "Unclassified"), round(w.get(s) * 100), round(vol), round(mdd),
                    round(beta), level, round(contribution.get(s))));
        }
        stocks.sort(Comparator.comparingDouble(StockRisk::weightPct).reversed());

        Map<String, Double> sectorPct = new LinkedHashMap<>();
        sectorW.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(e -> sectorPct.put(e.getKey(), round(e.getValue() * 100)));

        List<String> explanation = new ArrayList<>();
        explanation.add(String.format("Overall score %d/100 (%s) = weighted sum of %d components (weights re-normalised over available data).", score, category, comps.size()));
        for (RiskComponent c : comps) explanation.add(String.format("%s: %s -> sub-score %.0f (weight %.0f%%). %s", c.name(), c.rawLabel(), c.score(), c.weight() * 100, c.explanation()));
        w.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(e ->
                explanation.add(String.format("Largest position: %s at %.1f%% of the portfolio.", e.getKey(), e.getValue() * 100)));
        sectorPct.entrySet().stream().findFirst().ifPresent(e ->
                explanation.add(String.format("Largest sector: %s at %.1f%%.", e.getKey(), e.getValue())));
        explanation.add("Risk figures describe past price behaviour and are not a prediction.");

        return new RiskReport(score, category, round(100 - stockScore), pVol == null ? null : round(pVol * 100),
                pMdd == null ? null : round(pMdd * 100), round(pBeta), comps, stocks, sectorPct, explanation, notes,
                LocalDateTime.now(ZoneOffset.UTC));
    }

    /** Sorted dates present in every selected series (and in the benchmark if that leaves enough data). */
    static List<LocalDate> commonDates(List<String> symbols, Map<String, List<Candle>> history, List<Candle> benchmark, List<String> notes) {
        Set<LocalDate> common = null;
        for (String s : symbols) {
            Set<LocalDate> d = history.get(s).stream().map(Candle::date).collect(Collectors.toSet());
            if (common == null) common = new HashSet<>(d); else common.retainAll(d);
        }
        if (common == null) return List.of();
        if (benchmark != null) {
            Set<LocalDate> withB = new HashSet<>(common);
            withB.retainAll(benchmark.stream().map(Candle::date).collect(Collectors.toSet()));
            if (withB.size() >= 31) common = withB;
        }
        return common.stream().sorted().toList();
    }

    static List<Double> closesOn(List<Candle> candles, List<LocalDate> dates) {
        Map<LocalDate, Double> m = new HashMap<>();
        for (Candle c : candles) m.put(c.date(), c.close());
        List<Double> out = new ArrayList<>();
        for (LocalDate d : dates) {
            Double v = m.get(d);
            if (v != null) out.add(v);
        }
        return out;
    }

    private static double clamp(double v) { return Math.max(0, Math.min(100, v)); }
    private static Double round(Double v) { return v == null ? null : Math.round(v * 100.0) / 100.0; }
    private static double round(double v) { return Math.round(v * 100.0) / 100.0; }
}
