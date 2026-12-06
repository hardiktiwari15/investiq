package com.investiq.repository;

import com.investiq.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface WatchlistRepository extends JpaRepository<Watchlist, Long> {
    List<Watchlist> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Watchlist> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndSymbol(Long userId, String symbol);
    List<Watchlist> findByTargetPriceNotNullAndTargetNotifiedFalse();
}
