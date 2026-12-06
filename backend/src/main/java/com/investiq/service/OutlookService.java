package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.market.ChartData;
import com.investiq.market.MarketDataService;
import com.investiq.util.Indicators;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Transparent market-outlook heuristic. Signals (all in -1..1, weighted by position size):
 *   trend     = avg( close > SMA50 ? +1 : -1 , SMA20 > SMA50 ? +1 : -1 )
 *   momentum  = RSI14 mapped: >70 -> -0.5 (overbought), <30 -> +0.5 (oversold), else (RSI-50)/50
 *   sentiment = average news sentiment score (if news is available)
 * composite = 0.45 trend + 0.20 momentum + 0.35 sentiment   (0.65 / 0.35 without sentiment).
 * Scenario weights: bullish = 33.3 + 30*composite, bearish = 33.3 - 30*composite, neutral = remainder, with
 * volatility shifting weight between neutral and the tails. These are heuristic weights, NOT probabilities of return.
 */
@Service
public class OutlookService {
    public static final String DISCLAIMER = "Scenario weights are estimates from a simple heuristic on past prices and news tone. " +
            "They are not predictions, not investment advice and not guaranteed returns.";

    private final PortfolioService portfolio;
    private final MarketDataService market;
    private final SentimentService sentiment;
    private final RiskService risk;

    public OutlookService(PortfolioService portfolio, MarketDataService market, SentimentService sentiment, RiskService risk) {
        this.portfolio = portfolio; this.market = market; this.sentiment = sentiment; this.risk = risk;
    }

    public OutlookReport analyze(Long userId) {
        PortfolioSummary s = portfolio.summary(userId);
        List<String> notes = new ArrayList<>();
        Map<String, Double> values = new LinkedHashMap<>();
        if (s.holdings().isEmpty()) return marketOutlook(notes);
        for (HoldingView h : s.holdings()) {
            BigDecimal v = h.currentValue() != null ? h.currentValue() : h.invested();
            values.merge(h.symbol(), v.doubleValue(), Double::sum);
        }
        Map<String, List<Double>> closes = new HashMap<>();
        values.keySet().forEach(sym -> {
            Optional<ChartData> c = market.chart(sym);
            if (c.isPresent()) closes.put(sym, c.get().candles().stream().map(Candle::close).toList());
            else notes.add(sym + ": no price history");
        });
        Double sentimentScore = null;
        String sentimentWarning = null;
        if (!values.isEmpty()) {
            SentimentResponse sr = sentiment.forPortfolio(userId);
            if (!sr.articles().isEmpty()) sentimentScore = sr.avgScore();
            sentimentWarning = sr.warning();
        }
        if (sentimentScore == null) notes.add(sentimentWarning != null ? sentimentWarning : "No news articles available for sentiment.");
        Double vol = risk.analyze(userId).portfolioVolatilityPct();
        return compute(values, closes, sentimentScore, vol, notes);
    }

    /** No holdings yet: show the outlook for the overall Indian market (Nifty 50) instead of an empty page. */
    private OutlookReport marketOutlook(List<String> notes) {
        notes.add("You have no holdings yet, so this outlook is for the overall market (Nifty 50). Add stocks to get one for your portfolio.");
        Optional<ChartData> c = market.chart(MarketDataService.BENCHMARK);
        if (c.isEmpty()) {
            notes.add("Nifty 50 price history is unavailable right now.");
            return compute(Map.of(MarketDataService.BENCHMARK, 1.0), Map.of(), null, null, notes);
        }
        List<Double> closes = c.get().candles().stream().map(Candle::close).toList();
        Double sentimentScore = null;
        SentimentResponse sr = sentiment.search(null);
        if (!sr.articles().isEmpty()) sentimentScore = sr.avgScore();
        else notes.add(sr.warning() != null ? sr.warning() : "No news articles available for sentiment.");
        Double vol = closes.size() > 30 ? Indicators.annualVolatility(Indicators.returns(closes)) * 100 : null;
        return compute(Map.of(MarketDataService.BENCHMARK, 1.0), Map.of(MarketDataService.BENCHMARK, closes), sentimentScore, vol, notes);
    }

    public static OutlookReport compute(Map<String, Double> values, Map<String, List<Double>> closes, Double sentimentScore,
                                        Double portfolioVolPct, List<String> notes) {
        double total = values.entrySet().stream().filter(e -> closes.containsKey(e.getKey())).mapToDouble(Map.Entry::getValue).sum();
        double trend = 0, mom = 0;
        int covered = 0;
        for (var e : values.entrySet()) {
            List<Double> c = closes.get(e.getKey());
            if (c == null || c.size() < 51 || total <= 0) continue;
            double w = e.getValue() / total;
            double last = c.get(c.size() - 1), sma50 = Indicators.sma(c, 50), sma20 = Indicators.sma(c, 20);
            trend += w * (((last > sma50 ? 1 : -1) + (sma20 > sma50 ? 1 : -1)) / 2.0);
            Double rsi = Indicators.rsi(c, 14);
            mom += w * (rsi == null ? 0 : rsi > 70 ? -0.5 : rsi < 30 ? 0.5 : (rsi - 50) / 50);
            covered++;
        }
        List<String> signals = new ArrayList<>();
        if (covered == 0) {
            return new OutlookReport(List.of(), 0, List.of("Not enough price history to build an outlook."), DISCLAIMER,
                    "Heuristic composite of trend, momentum, news sentiment and volatility", LocalDateTime.now(ZoneOffset.UTC), notes);
        }
        double composite = sentimentScore != null ? 0.45 * trend + 0.20 * mom + 0.35 * sentimentScore : 0.65 * trend + 0.35 * mom;
        composite = Math.max(-1, Math.min(1, composite));

        double bull = 33.3 + 30 * composite, bear = 33.3 - 30 * composite, neutral = 100 - bull - bear;
        if (portfolioVolPct != null && portfolioVolPct >= 30) { neutral -= 6; bull += 3; bear += 3; }
        else if (portfolioVolPct != null && portfolioVolPct < 15) { neutral += 6; bull -= 3; bear -= 3; }
        double sum = bull + bear + neutral;
        bull = bull / sum * 100; bear = bear / sum * 100; neutral = neutral / sum * 100;

        List<String> bf = new ArrayList<>(), rf = new ArrayList<>(), nf = new ArrayList<>();
        bucket(trend, String.format("Price trend (SMA20/SMA50 and price vs SMA50): %.2f", trend), bf, rf, nf);
        bucket(mom, String.format("Momentum (RSI-based): %.2f", mom), bf, rf, nf);
        if (sentimentScore != null) bucket(sentimentScore, String.format("News sentiment: %.2f", sentimentScore), bf, rf, nf);
        if (portfolioVolPct != null) {
            String t = String.format("Portfolio volatility %.1f%% annualised", portfolioVolPct);
            if (portfolioVolPct >= 30) { bf.add(t + " (wider swings possible both ways)"); rf.add(t + " (wider swings possible both ways)"); }
            else if (portfolioVolPct < 15) nf.add(t + " (calm regime favours range-bound moves)");
            else nf.add(t);
        }
        signals.add(String.format("Trend %.2f, momentum %.2f, sentiment %s, composite %.2f (-1 bearish to +1 bullish)", trend, mom,
                sentimentScore == null ? "n/a" : String.format("%.2f", sentimentScore), composite));
        List<Scenario> sc = List.of(new Scenario("Bullish", r1(bull), bf.isEmpty() ? List.of("No strongly positive signals") : bf),
                new Scenario("Neutral", r1(neutral), nf.isEmpty() ? List.of("No dominant mixed signals") : nf),
                new Scenario("Bearish", r1(bear), rf.isEmpty() ? List.of("No strongly negative signals") : rf));
        return new OutlookReport(sc, Math.round(composite * 1000) / 1000.0, signals, DISCLAIMER,
                "Heuristic composite of trend, momentum, news sentiment and volatility", LocalDateTime.now(ZoneOffset.UTC), notes);
    }

    private static void bucket(double v, String text, List<String> bull, List<String> bear, List<String> neutral) {
        if (v > 0.2) bull.add(text); else if (v < -0.2) bear.add(text); else neutral.add(text);
    }
    private static double r1(double v) { return Math.round(v * 10) / 10.0; }
}
