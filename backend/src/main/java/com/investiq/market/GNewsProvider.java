package com.investiq.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** GNews (https://gnews.io) search API. Requires NEWS_API_KEY; without it news features report "not configured". */
@Component
public class GNewsProvider implements NewsProvider {
    private final String apiKey;
    private final RestClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public GNewsProvider(@Value("${investiq.news.api-key:}") String apiKey) {
        this.apiKey = apiKey;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000);
        f.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(f).baseUrl("https://gnews.io").build();
    }

    @Override public boolean isConfigured() { return apiKey != null && !apiKey.isBlank(); }

    private static final long MIN_GAP_MS = 1200; // GNews free plan allows about one request per second
    private long lastCallMs = 0;

    private synchronized void throttle() throws InterruptedException {
        long wait = lastCallMs + MIN_GAP_MS - System.currentTimeMillis();
        if (wait > 0) Thread.sleep(wait);
        lastCallMs = System.currentTimeMillis();
    }

    @Override
    public List<Article> search(String query, int max) throws NewsException {
        if (!isConfigured()) throw new NewsException("News API key is not configured (set NEWS_API_KEY)");
        try {
            throttle();
            String body = client.get().uri(b -> b.path("/api/v4/search").queryParam("q", query.contains("\"") ? query : "\"" + query + "\"").queryParam("lang", "en").queryParam("country", "in")
                    .queryParam("max", Math.min(max, 10)).queryParam("sortby", "publishedAt").queryParam("apikey", apiKey).build())
                    .retrieve().body(String.class);
            return parse(mapper.readTree(body));
        } catch (Exception e) {
            throw new NewsException("News provider request failed", e);
        }
    }

    public List<Article> parse(JsonNode root) {
        List<Article> out = new ArrayList<>();
        for (JsonNode a : root.path("articles")) {
            if (!a.hasNonNull("title") || !a.hasNonNull("url")) continue;
            out.add(new Article(a.get("title").asText(), a.path("description").asText(null),
                    a.path("source").path("name").asText(null), a.get("url").asText(),
                    OffsetDateTime.parse(a.path("publishedAt").asText()).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime()));
        }
        return out;
    }
}
