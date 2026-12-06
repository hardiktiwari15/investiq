package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.entity.StockHolding;
import com.investiq.market.ChartData;
import com.investiq.market.MarketDataService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class DashboardService {
    private final PortfolioService portfolio;
    private final RiskService risk;
    private final SentimentService sentiment;
    private final AlertService alerts;
    private final NotificationService notifications;
    private final MarketDataService market;

    public DashboardService(PortfolioService portfolio, RiskService risk, SentimentService sentiment, AlertService alerts,
                            NotificationService notifications, MarketDataService market) {
        this.portfolio = portfolio; this.risk = risk; this.sentiment = sentiment; this.alerts = alerts;
        this.notifications = notifications; this.market = market;
    }

    public DashboardResponse build(Long userId) {
        List<String> warnings = new ArrayList<>();
        PortfolioSummary summary = portfolio.summary(userId);
        if (summary.unpricedCount() > 0) warnings.add(summary.unpricedCount() + " holding(s) have no market price right now.");

        RiskReport riskReport = null;
        try { riskReport = risk.analyze(userId); } catch (Exception e) { warnings.add("Risk analysis unavailable: " + e.getMessage()); }

        SentimentResponse sent = null;
        try {
            sent = sentiment.forPortfolio(userId);
            if (sent.warning() != null) warnings.add(sent.warning());
        } catch (Exception e) { warnings.add("Sentiment unavailable: " + e.getMessage()); }

        List<HoldingView> priced = summary.holdings().stream().filter(h -> h.returnPct() != null).toList();
        List<HoldingView> top = priced.stream().sorted(Comparator.comparing(HoldingView::returnPct).reversed()).limit(3).toList();
        List<HoldingView> worst = priced.stream().sorted(Comparator.comparing(HoldingView::returnPct)).limit(3).toList();

        List<AllocationSlice> allocation = slices(summary.holdings(), HoldingView::symbol);
        List<AllocationSlice> sectors = slices(summary.holdings(), h -> h.sector() == null || h.sector().isBlank() ? "Unclassified" : h.sector());

        List<PerformancePoint> perf = new ArrayList<>();
        try { perf = performance(portfolio.holdingsOf(userId)); } catch (Exception e) { warnings.add("Performance chart unavailable"); }

        return new DashboardResponse(summary, riskReport, top, worst, allocation, sectors, perf, sent,
                alerts.list(userId).stream().filter(AlertView::active).toList(), notifications.unread(userId), warnings);
    }

    private static List<AllocationSlice> slices(List<HoldingView> hs, java.util.function.Function<HoldingView, String> key) {
        Map<String, Double> m = new LinkedHashMap<>();
        double total = 0;
        for (HoldingView h : hs) {
            double v = (h.currentValue() != null ? h.currentValue() : h.invested()).doubleValue();
            m.merge(key.apply(h), v, Double::sum);
            total += v;
        }
        final double t = total;
        return m.entrySet().stream().map(e -> new AllocationSlice(e.getKey(), Math.round(e.getValue() * 100) / 100.0,
                t == 0 ? 0 : Math.round(e.getValue() / t * 10000) / 100.0)).sorted(Comparator.comparingDouble(AllocationSlice::value).reversed()).toList();
    }

    /** Value of the user's current holdings over the last ~6 months of closes (holdings count from their purchase date). */
    List<PerformancePoint> performance(List<StockHolding> holdings) {
        Map<String, TreeMap<LocalDate, Double>> closes = new HashMap<>();
        TreeSet<LocalDate> dates = new TreeSet<>();
        LocalDate from = LocalDate.now().minusDays(180);
        for (StockHolding h : holdings) {
            if (closes.containsKey(h.getSymbol())) continue;
            Optional<ChartData> c = market.chart(h.getSymbol());
            if (c.isEmpty()) continue;
            TreeMap<LocalDate, Double> m = new TreeMap<>();
            c.get().candles().forEach(k -> { m.put(k.date(), k.close()); if (!k.date().isBefore(from)) dates.add(k.date()); });
            closes.put(h.getSymbol(), m);
        }
        List<PerformancePoint> out = new ArrayList<>();
        for (LocalDate d : dates) {
            double value = 0, invested = 0;
            boolean any = false;
            for (StockHolding h : holdings) {
                TreeMap<LocalDate, Double> m = closes.get(h.getSymbol());
                if (m == null || h.getPurchaseDate().isAfter(d)) continue;
                Map.Entry<LocalDate, Double> e = m.floorEntry(d);
                if (e == null) continue;
                any = true;
                value += h.getQuantity().doubleValue() * e.getValue();
                invested += h.getQuantity().doubleValue() * h.getAvgBuyPrice().doubleValue();
            }
            if (any) out.add(new PerformancePoint(d, Math.round(value * 100) / 100.0, Math.round(invested * 100) / 100.0));
        }
        return out;
    }
}
