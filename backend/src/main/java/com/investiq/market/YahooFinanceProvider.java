package com.investiq.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.investiq.dto.Dto.Candle;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Yahoo Finance public chart endpoint (no API key). Supports NSE (.NS) and BSE (.BO) symbols.
 * Data is delayed (typically ~15 minutes for Indian exchanges) and is never presented as live.
 */
@Component
public class YahooFinanceProvider implements MarketDataProvider {
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private final RestClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public YahooFinanceProvider() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000);
        f.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(f)
                .baseUrl("https://query1.finance.yahoo.com")
                .defaultHeader("User-Agent", "Mozilla/5.0 (compatible; InvestIQ/1.0)")
                .build();
    }

    @Override
    public ChartData fetchChart(String symbol, String range) throws MarketDataException {
        try {
            String body = client.get()
                    .uri("/v8/finance/chart/{s}?range={r}&interval=1d", symbol, range)
                    .retrieve().body(String.class);
            return parse(symbol, mapper.readTree(body));
        } catch (HttpClientErrorException e) {
            boolean rl = e.getStatusCode().value() == 429;
            throw new MarketDataException("Provider returned HTTP " + e.getStatusCode().value() + " for " + symbol, rl, e);
        } catch (MarketDataException e) {
            throw e;
        } catch (Exception e) {
            throw new MarketDataException("Market data provider unreachable for " + symbol, false, e);
        }
    }

    public ChartData parse(String symbol, JsonNode root) throws MarketDataException {
        JsonNode result = root.path("chart").path("result");
        if (!result.isArray() || result.isEmpty()) {
            throw new MarketDataException("No market data found for symbol " + symbol, false);
        }
        JsonNode r = result.get(0), meta = r.path("meta");
        JsonNode ts = r.path("timestamp"), q = r.path("indicators").path("quote").path(0);
        List<Candle> candles = new ArrayList<>();
        for (int i = 0; i < ts.size(); i++) {
            JsonNode close = q.path("close").path(i);
            if (close.isNull() || close.isMissingNode()) continue;
            candles.add(new Candle(
                    Instant.ofEpochSecond(ts.get(i).asLong()).atZone(IST).toLocalDate(),
                    num(q.path("open").path(i), close.asDouble()), num(q.path("high").path(i), close.asDouble()),
                    num(q.path("low").path(i), close.asDouble()), close.asDouble(),
                    q.path("volume").path(i).asLong(0)));
        }
        if (candles.isEmpty() || !meta.hasNonNull("regularMarketPrice")) {
            throw new MarketDataException("No price data available for " + symbol, false);
        }
        long t = meta.path("regularMarketTime").asLong(0);
        LocalDateTime asOf = t > 0 ? LocalDateTime.ofInstant(Instant.ofEpochSecond(t), ZoneOffset.UTC) : LocalDateTime.now(ZoneOffset.UTC);
        String name = meta.hasNonNull("longName") ? meta.get("longName").asText() : meta.path("shortName").asText(null);
        return new ChartData(symbol, name, meta.path("exchangeName").asText(null), meta.path("currency").asText(null),
                meta.get("regularMarketPrice").asDouble(), asOf,
                meta.hasNonNull("fiftyTwoWeekHigh") ? meta.get("fiftyTwoWeekHigh").asDouble() : null,
                meta.hasNonNull("fiftyTwoWeekLow") ? meta.get("fiftyTwoWeekLow").asDouble() : null,
                candles, "Yahoo Finance");
    }

    private static double num(JsonNode n, double fallback) { return n.isNull() || n.isMissingNode() ? fallback : n.asDouble(); }
}
