package com.investiq.repository;

import com.investiq.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface PriceAlertRepository extends JpaRepository<PriceAlert, Long> {
    List<PriceAlert> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<PriceAlert> findByIdAndUserId(Long id, Long userId);
    List<PriceAlert> findByActiveTrue();
    List<PriceAlert> findByUserIdAndActiveTrue(Long userId);
}
