package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.entity.Watchlist;
import com.investiq.exception.ConflictException;
import com.investiq.exception.ResourceNotFoundException;
import com.investiq.market.MarketDataService;
import com.investiq.repository.UserRepository;
import com.investiq.repository.WatchlistRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
public class WatchlistService {
    private final WatchlistRepository repo;
    private final UserRepository users;
    private final MarketDataService market;

    public WatchlistService(WatchlistRepository repo, UserRepository users, MarketDataService market) {
        this.repo = repo; this.users = users; this.market = market;
    }

    public List<WatchlistView> list(Long userId) {
        return repo.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::view).toList();
    }

    public WatchlistView add(Long userId, WatchlistRequest r) {
        String sym = r.symbol().trim().toUpperCase(Locale.ROOT);
        if (repo.existsByUserIdAndSymbol(userId, sym)) throw new ConflictException(sym + " is already in your watchlist");
        Watchlist w = new Watchlist();
        w.setUser(users.getReferenceById(userId));
        w.setSymbol(sym);
        w.setCompanyName(r.companyName() == null || r.companyName().isBlank() ? null : r.companyName().trim());
        w.setTargetPrice(r.targetPrice());
        return view(repo.save(w));
    }

    public WatchlistView setTarget(Long userId, Long id, BigDecimal target) {
        Watchlist w = repo.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Watchlist item not found"));
        w.setTargetPrice(target);
        return view(repo.save(w));
    }

    public void remove(Long userId, Long id) {
        repo.delete(repo.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Watchlist item not found")));
    }

    private WatchlistView view(Watchlist w) {
        QuoteView q = market.quote(w.getSymbol()).orElse(null);
        BigDecimal dist = null;
        if (q != null && w.getTargetPrice() != null && q.price().signum() != 0) {
            dist = w.getTargetPrice().subtract(q.price()).divide(q.price(), 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
        }
        return new WatchlistView(w.getId(), w.getSymbol(), w.getCompanyName() != null ? w.getCompanyName() : q == null ? null : q.companyName(),
                w.getTargetPrice(), q == null ? null : q.price(), q == null ? null : q.changePct(), dist,
                q == null ? null : q.asOf(), q == null ? "UNAVAILABLE" : q.status());
    }
}
