package com.investiq.repository;

import com.investiq.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface StockHoldingRepository extends JpaRepository<StockHolding, Long> {
    List<StockHolding> findByPortfolioId(Long portfolioId);
    Optional<StockHolding> findByIdAndPortfolioUserId(Long id, Long userId);
}
