package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.entity.MarketNews;
import com.investiq.entity.SentimentRecord;
import com.investiq.market.NewsProvider;
import com.investiq.market.NewsProvider.NewsException;
import com.investiq.repository.MarketNewsRepository;
import com.investiq.repository.SentimentRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SentimentService {
    private static final Logger log = LoggerFactory.getLogger(SentimentService.class);
    private final NewsProvider provider;
    private final SentimentAnalyzer analyzer;
    private final MarketNewsRepository newsRepo;
    private final SentimentRecordRepository sentimentRepo;
    private final PortfolioService portfolio;
    private final long ttlMinutes;

    public SentimentService(NewsProvider provider, SentimentAnalyzer analyzer, MarketNewsRepository newsRepo,
                            SentimentRecordRepository sentimentRepo, PortfolioService portfolio,
                            @Value("${investiq.news.ttl-minutes:30}") long ttlMinutes) {
        this.provider = provider; this.analyzer = analyzer; this.newsRepo = newsRepo;
        this.sentimentRepo = sentimentRepo; this.portfolio = portfolio; this.ttlMinutes = ttlMinutes;
    }

    /** News for a free-text query (company name or stock symbol). */
    public SentimentResponse search(String query) {
        String text = query == null || query.isBlank() ? "Indian stock market" : query.trim();
        return build(fetch(text), warnings.get());
    }

    /** News across the user's top holdings. */
    public SentimentResponse forPortfolio(Long userId) {
        List<String> queries = portfolio.holdingsOf(userId).stream()
                .map(h -> h.getCompanyName() != null && !h.getCompanyName().isBlank() ? h.getCompanyName() : base(h.getSymbol()))
                .distinct().limit(4).toList();
        if (queries.isEmpty()) queries = List.of("Indian stock market");
        List<MarketNews> all = new ArrayList<>();
        StringBuilder warn = new StringBuilder();
        for (String q : queries) {
            all.addAll(fetch(q));
            if (warnings.get() != null && warn.indexOf(warnings.get()) < 0) warn.append(warnings.get()).append(' ');
        }
        all.sort(Comparator.comparing(MarketNews::getPublishedAt).reversed());
        return build(all, warn.length() == 0 ? null : warn.toString().trim());
    }

    private final ThreadLocal<String> warnings = new ThreadLocal<>();

    private List<MarketNews> fetch(String text) {
        warnings.remove();
        // "v3|" invalidates older cached rows that were stored before the relevance filter existed
        String key = "v3|" + text.toLowerCase(Locale.ROOT);
        if (key.length() > 120) key = key.substring(0, 120);
        Optional<MarketNews> latest = newsRepo.findFirstByQueryKeyOrderByFetchedAtDesc(key);
        boolean fresh = latest.isPresent() && latest.get().getFetchedAt().isAfter(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(ttlMinutes));
        if (!fresh) {
            try {
                refresh(key, text);
            } catch (NewsException e) {
                warnings.set(provider.isConfigured() ? "News provider unavailable; showing previously stored articles."
                        : "News API key is not configured; no news can be fetched.");
                log.warn("News fetch failed for '{}': {}", text, e.getMessage());
            }
        }
        return newsRepo.findByQueryKeyOrderByPublishedAtDesc(key, PageRequest.of(0, 50));
    }

    private void refresh(String key, String text) throws NewsException {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String term = relevanceTerm(text);
        for (NewsProvider.Article a : provider.search(text, 10)) {
            if (term != null && !mentions(a, term)) continue;
            if (a.url().length() > 700 || newsRepo.findFirstByQueryKeyAndUrl(key, a.url()).isPresent()) continue;
            MarketNews n = new MarketNews();
            n.setQueryKey(key);
            n.setTitle(a.title().length() > 500 ? a.title().substring(0, 500) : a.title());
            n.setDescription(a.description());
            n.setSource(a.source());
            n.setUrl(a.url());
            n.setPublishedAt(a.publishedAt());
            n.setFetchedAt(now);
            n = newsRepo.save(n);
            SentimentAnalyzer.Result r = analyzer.analyze(a.title(), a.description());
            SentimentRecord s = new SentimentRecord();
            s.setNews(n); s.setLabel(r.label()); s.setScore(BigDecimal.valueOf(r.score())); s.setMethod(SentimentAnalyzer.METHOD);
            sentimentRepo.save(s);
        }
    }

    private static final String GENERIC_QUERY = "indian stock market";

    /** Main word of a company/symbol query, e.g. "Reliance Industries Limited" -> "reliance". Null for the generic market query. */
    static String relevanceTerm(String text) {
        String t = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty() || t.equals(GENERIC_QUERY)) return null;
        return t.split("[\\s,.]+")[0];
    }

    /** Keeps only articles whose title or description actually mention the searched company. */
    static boolean mentions(NewsProvider.Article a, String term) {
        String hay = ((a.title() == null ? "" : a.title()) + " " + (a.description() == null ? "" : a.description())).toLowerCase(Locale.ROOT);
        return java.util.regex.Pattern.compile("(?<![\\p{L}\\p{N}-])" + java.util.regex.Pattern.quote(term) + "(?![\\p{L}\\p{N}])").matcher(hay).find();
    }

    SentimentResponse build(List<MarketNews> rows, String warning) {
        Map<Long, SentimentRecord> byNews = sentimentRepo.findByNewsIdIn(rows.stream().map(MarketNews::getId).toList())
                .stream().collect(Collectors.toMap(s -> s.getNews().getId(), s -> s, (a, b) -> a));
        List<NewsItem> items = new ArrayList<>();
        for (MarketNews n : rows) {
            SentimentRecord s = byNews.get(n.getId());
            items.add(new NewsItem(n.getId(), n.getTitle(), n.getDescription(), n.getSource(), n.getUrl(), n.getPublishedAt(),
                    s == null ? "Neutral" : s.getLabel(), s == null ? 0 : s.getScore().doubleValue()));
        }
        return summarize(items, rows.stream().map(MarketNews::getFetchedAt).max(Comparator.naturalOrder()).orElse(null), warning);
    }

    static SentimentResponse summarize(List<NewsItem> items, LocalDateTime lastUpdated, String warning) {
        Map<String, Integer> dist = new LinkedHashMap<>();
        dist.put("Positive", 0); dist.put("Neutral", 0); dist.put("Negative", 0);
        items.forEach(i -> dist.merge(i.sentiment(), 1, Integer::sum));
        double avg = items.stream().mapToDouble(NewsItem::sentimentScore).average().orElse(0);
        Map<LocalDate, List<NewsItem>> byDay = new TreeMap<>();
        items.forEach(i -> byDay.computeIfAbsent(i.publishedAt().toLocalDate(), d -> new ArrayList<>()).add(i));
        List<SentimentDay> history = byDay.entrySet().stream().map(e -> new SentimentDay(e.getKey(),
                (int) e.getValue().stream().filter(i -> i.sentiment().equals("Positive")).count(),
                (int) e.getValue().stream().filter(i -> i.sentiment().equals("Negative")).count(),
                (int) e.getValue().stream().filter(i -> i.sentiment().equals("Neutral")).count(),
                Math.round(e.getValue().stream().mapToDouble(NewsItem::sentimentScore).average().orElse(0) * 1000) / 1000.0)).toList();
        String trend = "Insufficient data";
        if (history.size() >= 2) {
            int split = Math.max(1, history.size() - Math.min(3, history.size() / 2 == 0 ? 1 : history.size() / 2));
            double recent = history.subList(split, history.size()).stream().mapToDouble(SentimentDay::avgScore).average().orElse(0);
            double earlier = history.subList(0, split).stream().mapToDouble(SentimentDay::avgScore).average().orElse(0);
            trend = recent - earlier > 0.1 ? "Improving" : recent - earlier < -0.1 ? "Worsening" : "Stable";
        }
        return new SentimentResponse(items, dist, Math.round(avg * 1000) / 1000.0, trend, history, lastUpdated,
                SentimentAnalyzer.METHOD, warning);
    }

    private static String base(String symbol) { int i = symbol.indexOf('.'); return i > 0 ? symbol.substring(0, i) : symbol; }
}
