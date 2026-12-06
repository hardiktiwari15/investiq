package com.investiq.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Looks up Indian (NSE/BSE) stocks by name or symbol using Yahoo Finance's public search endpoint. Never invents results. */
@Service
public class StockSearchService {
    private static final Logger log = LoggerFactory.getLogger(StockSearchService.class);
    public record StockHit(String symbol, String name, String exchange, String sector) {}

    private final RestClient client;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Object[]> cache = new ConcurrentHashMap<>(); // key -> {expiryMillis, List<StockHit>}

    public StockSearchService() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(4000);
        f.setReadTimeout(6000);
        this.client = RestClient.builder().requestFactory(f).baseUrl("https://query2.finance.yahoo.com")
                .defaultHeader("User-Agent", "Mozilla/5.0 (compatible; InvestIQ/1.0)").build();
    }

    @SuppressWarnings("unchecked")
    public List<StockHit> search(String query) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 2 || q.length() > 40) return List.of();
        String key = q.toLowerCase(Locale.ROOT);
        Object[] hit = cache.get(key);
        if (hit != null && (long) hit[0] > System.currentTimeMillis()) return (List<StockHit>) hit[1];
        try {
            String body = client.get().uri(b -> b.path("/v1/finance/search").queryParam("q", q)
                    .queryParam("quotesCount", 12).queryParam("newsCount", 0).build()).retrieve().body(String.class);
            List<StockHit> out = parse(mapper.readTree(body));
            if (cache.size() > 500) cache.clear();
            cache.put(key, new Object[]{System.currentTimeMillis() + 10 * 60_000L, out});
            return out;
        } catch (Exception e) {
            log.warn("Stock search failed for '{}': {}", q, e.getMessage());
            return List.of();
        }
    }

    /** Keeps NSE/BSE equities only; NSE symbols are returned without the .NS suffix, BSE keep .BO. NSE wins over BSE for the same company. */
    public static List<StockHit> parse(JsonNode root) {
        Map<String, StockHit> byName = new LinkedHashMap<>();
        for (JsonNode n : root.path("quotes")) {
            if (!"EQUITY".equals(n.path("quoteType").asText())) continue;
            String sym = n.path("symbol").asText("");
            boolean nse = sym.endsWith(".NS"), bse = sym.endsWith(".BO");
            if (!nse && !bse) continue;
            String name = n.path("longname").asText(n.path("shortname").asText(sym));
            String shown = nse ? sym.substring(0, sym.length() - 3) : sym;
            String sector = n.hasNonNull("sectorDisp") ? n.get("sectorDisp").asText() : null;
            StockHit h = new StockHit(shown, name, nse ? "NSE" : "BSE", sector);
            StockHit prev = byName.get(name.toLowerCase(Locale.ROOT));
            if (prev == null || (nse && "BSE".equals(prev.exchange()))) byName.put(name.toLowerCase(Locale.ROOT), h);
        }
        return new ArrayList<>(byName.values());
    }
}
