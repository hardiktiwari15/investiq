package com.investiq.market;

import com.investiq.dto.Dto.Candle;
import com.investiq.dto.Dto.QuoteView;
import com.investiq.entity.StockPrice;
import com.investiq.exception.ServiceUnavailableException;
import com.investiq.repository.StockPriceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single entry point for market data. Responsibilities: symbol normalisation, TTL cache, provider
 * back-off on rate limits, persistence of the last known price and honest status labelling
 * (DELAYED for fresh provider data, STALE for the last stored price when the provider fails).
 * It never invents a price: when nothing is known the result is empty.
 */
@Service
public class MarketDataService {
    private static final Logger log = LoggerFactory.getLogger(MarketDataService.class);
    public static final String BENCHMARK = "^NSEI";

    private record Cached(ChartData data, long expiresAtMs) {}

    private final MarketDataProvider provider;
    private final StockPriceRepository priceRepo;
    private final long ttlMs;
    private final ConcurrentHashMap<String, Cached> cache = new ConcurrentHashMap<>();
    private volatile long backoffUntilMs = 0;

    public MarketDataService(MarketDataProvider provider, StockPriceRepository priceRepo,
                             @Value("${investiq.market.chart-ttl-seconds:600}") long ttlSeconds) {
        this.provider = provider;
        this.priceRepo = priceRepo;
        this.ttlMs = ttlSeconds * 1000;
    }

    /** "RELIANCE" -> "RELIANCE.NS"; symbols that already carry a suffix or start with ^ are kept. */
    public static String normalize(String symbol) {
        String s = symbol.trim().toUpperCase(Locale.ROOT);
        if (s.startsWith("^") || s.contains(".")) return s;
        return s + ".NS";
    }

    /** Chart (1y daily) with cache; empty if the provider is down and nothing is cached. */
    public Optional<ChartData> chart(String symbol) {
        String key = normalize(symbol);
        Cached c = cache.get(key);
        long now = System.currentTimeMillis();
        if (c != null && c.expiresAtMs > now) return Optional.of(c.data);
        if (now < backoffUntilMs) return Optional.ofNullable(c).map(Cached::data); // serve stale during back-off
        try {
            ChartData data = provider.fetchChart(key, "1y");
            cache.put(key, new Cached(data, now + ttlMs));
            persist(key, data);
            return Optional.of(data);
        } catch (MarketDataProvider.MarketDataException e) {
            if (e.isRateLimited()) backoffUntilMs = now + 60_000;
            log.warn("Market data failure for {}: {}", key, e.getMessage());
            return Optional.ofNullable(c).map(Cached::data);
        }
    }

    public Optional<QuoteView> quote(String symbol) {
        String key = normalize(symbol);
        Optional<ChartData> cd = chart(key);
        if (cd.isPresent()) return Optional.of(toQuote(key, cd.get()));
        // provider failed and nothing cached: fall back to the last stored price, clearly marked STALE
        return priceRepo.findFirstBySymbolOrderByAsOfDesc(key).map(p -> new QuoteView(key, null, null, p.getCurrency(),
                p.getPrice(), p.getPreviousClose(), changePct(p.getPrice(), p.getPreviousClose()), p.getVolume(),
                null, null, p.getAsOf(), "STALE", p.getSource()));
    }

    public List<Candle> history(String symbol) {
        return chart(symbol).map(ChartData::candles)
                .orElseThrow(() -> new ServiceUnavailableException("Market data is currently unavailable for " + symbol));
    }

    public QuoteView quoteOrThrow(String symbol) {
        return quote(symbol).orElseThrow(() -> new ServiceUnavailableException("No price available for " + symbol));
    }

    private QuoteView toQuote(String key, ChartData d) {
        List<Candle> c = d.candles();
        Candle last = c.get(c.size() - 1);
        // previous close = close of the bar before the latest trading day
        // If the latest candle IS the current trading bar (its close matches the quoted price within rounding),
        // the previous close is the bar before it; otherwise the latest candle is itself the previous close.
        boolean lastBarIsCurrent = Math.abs(last.close() - d.lastPrice()) <= Math.max(0.01, d.lastPrice() * 1e-4);
        double prev = lastBarIsCurrent && c.size() >= 2 ? c.get(c.size() - 2).close() : last.close();
        BigDecimal price = bd(d.lastPrice()), pc = bd(prev);
        return new QuoteView(key, d.companyName(), d.exchange(), d.currency(), price, pc, changePct(price, pc),
                last.volume(), d.fiftyTwoWeekHigh() == null ? null : bd(d.fiftyTwoWeekHigh()),
                d.fiftyTwoWeekLow() == null ? null : bd(d.fiftyTwoWeekLow()), d.lastPriceTime(), "DELAYED", d.source());
    }

    private void persist(String key, ChartData d) {
        try {
            List<Candle> c = d.candles();
            double prev = c.size() >= 2 ? c.get(c.size() - 2).close() : c.get(0).close();
            Optional<StockPrice> last = priceRepo.findFirstBySymbolOrderByAsOfDesc(key);
            if (last.isPresent() && !d.lastPriceTime().isAfter(last.get().getAsOf())) return;
            StockPrice p = new StockPrice();
            p.setSymbol(key); p.setPrice(bd(d.lastPrice())); p.setPreviousClose(bd(prev));
            p.setVolume(c.get(c.size() - 1).volume()); p.setCurrency(d.currency());
            p.setAsOf(d.lastPriceTime()); p.setFetchedAt(LocalDateTime.now(ZoneOffset.UTC)); p.setSource(d.source());
            priceRepo.save(p);
        } catch (Exception e) {
            log.warn("Could not persist price for {}: {}", key, e.getMessage());
        }
    }

    static BigDecimal bd(double v) { return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP); }

    static BigDecimal changePct(BigDecimal price, BigDecimal prev) {
        if (price == null || prev == null || prev.signum() == 0) return null;
        return price.subtract(prev).divide(prev, 6, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
    }

    public Duration cacheTtl() { return Duration.ofMillis(ttlMs); }
}
