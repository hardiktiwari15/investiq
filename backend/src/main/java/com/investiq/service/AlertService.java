package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.entity.PriceAlert;
import com.investiq.entity.StockHolding;
import com.investiq.entity.User;
import com.investiq.exception.ResourceNotFoundException;
import com.investiq.market.MarketDataService;
import com.investiq.repository.PriceAlertRepository;
import com.investiq.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AlertService {
    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private final PriceAlertRepository repo;
    private final UserRepository users;
    private final MarketDataService market;
    private final NotificationService notifications;
    private final PortfolioService portfolio;
    private final SentimentService sentiment;

    public AlertService(PriceAlertRepository repo, UserRepository users, MarketDataService market,
                        NotificationService notifications, PortfolioService portfolio, SentimentService sentiment) {
        this.repo = repo; this.users = users; this.market = market; this.notifications = notifications;
        this.portfolio = portfolio; this.sentiment = sentiment;
    }

    public List<AlertView> list(Long userId) { return repo.findByUserIdOrderByCreatedAtDesc(userId).stream().map(AlertService::view).toList(); }

    public AlertView create(Long userId, AlertRequest r) {
        PriceAlert a = new PriceAlert();
        a.setUser(users.getReferenceById(userId));
        a.setSymbol(r.symbol().trim().toUpperCase(Locale.ROOT));
        a.setTargetPrice(r.targetPrice());
        a.setDirection(r.direction());
        return view(repo.save(a));
    }

    public void delete(Long userId, Long id) {
        repo.delete(repo.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Alert not found")));
    }

    /** Evaluates all price alerts, portfolio-loss and negative-news conditions for one user. Returns notifications created. */
    public int evaluate(Long userId) {
        int created = 0;
        for (PriceAlert a : repo.findByUserIdAndActiveTrue(userId)) {
            Optional<QuoteView> q = market.quote(a.getSymbol());
            if (q.isEmpty() || "STALE".equals(q.get().status())) continue; // never trigger on stale data
            BigDecimal p = q.get().price();
            boolean hit = "ABOVE".equals(a.getDirection()) ? p.compareTo(a.getTargetPrice()) >= 0 : p.compareTo(a.getTargetPrice()) <= 0;
            if (hit) {
                a.setActive(false);
                a.setTriggeredAt(LocalDateTime.now());
                repo.save(a);
                notifications.create(userId, "PRICE_ALERT", String.format("%s is %s your target %s (delayed price %s).", a.getSymbol(),
                        "ABOVE".equals(a.getDirection()) ? "at or above" : "at or below", a.getTargetPrice().stripTrailingZeros().toPlainString(),
                        p.stripTrailingZeros().toPlainString()), null);
                created++;
            }
        }
        created += checkPortfolioLoss(userId);
        created += checkNegativeNews(userId);
        return created;
    }

    private int checkPortfolioLoss(Long userId) {
        User u = users.findById(userId).orElse(null);
        if (u == null) return 0;
        PortfolioSummary s = portfolio.summary(userId);
        if (s.returnPct() == null) return 0;
        if (s.returnPct().compareTo(u.getLossAlertThresholdPct().negate()) <= 0) {
            String key = "loss:" + java.time.LocalDate.now();
            if (notifications.create(userId, "PORTFOLIO_LOSS", String.format("Your portfolio is down %s%% overall, beyond your %s%% loss alert threshold.",
                    s.returnPct().abs().toPlainString(), u.getLossAlertThresholdPct().stripTrailingZeros().toPlainString()), key)) return 1;
        }
        return 0;
    }

    private int checkNegativeNews(Long userId) {
        int created = 0;
        try {
            List<StockHolding> held = portfolio.holdingsOf(userId);
            if (held.isEmpty()) return 0;
            SentimentResponse r = sentiment.forPortfolio(userId);
            LocalDateTime cutoff = LocalDateTime.now(java.time.ZoneOffset.UTC).minusHours(24);
            for (NewsItem n : r.articles()) {
                if (n.publishedAt().isAfter(cutoff) && n.sentimentScore() <= -0.5) {
                    String key = "news:" + UUID.nameUUIDFromBytes(n.url().getBytes(StandardCharsets.UTF_8));
                    if (notifications.create(userId, "NEWS_ALERT", "Negative news: " + n.title(), key)) created++;
                }
            }
        } catch (Exception e) {
            log.warn("News alert check failed for user {}: {}", userId, e.getMessage());
        }
        return created;
    }

    @Scheduled(fixedDelayString = "${investiq.alerts.interval-ms:900000}", initialDelay = 60_000)
    public void scheduledEvaluation() {
        for (User u : users.findAll()) {
            try { evaluate(u.getId()); } catch (Exception e) { log.warn("Alert evaluation failed for user {}: {}", u.getId(), e.getMessage()); }
        }
    }

    private static AlertView view(PriceAlert a) {
        return new AlertView(a.getId(), a.getSymbol(), a.getTargetPrice(), a.getDirection(), a.isActive(), a.getTriggeredAt(), a.getCreatedAt());
    }
}
