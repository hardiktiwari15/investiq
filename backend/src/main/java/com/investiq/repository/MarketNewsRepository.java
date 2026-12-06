package com.investiq.repository;

import com.investiq.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface MarketNewsRepository extends JpaRepository<MarketNews, Long> {
    List<MarketNews> findByQueryKeyOrderByPublishedAtDesc(String queryKey, Pageable pageable);
    Optional<MarketNews> findFirstByQueryKeyOrderByFetchedAtDesc(String queryKey);
    Optional<MarketNews> findFirstByQueryKeyAndUrl(String queryKey, String url);
}
