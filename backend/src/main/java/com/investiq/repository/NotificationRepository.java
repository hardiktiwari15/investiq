package com.investiq.repository;

import com.investiq.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    long countByUserIdAndReadFlagFalse(Long userId);
    boolean existsByUserIdAndRefKey(Long userId, String refKey);
    boolean existsByUserIdAndTypeAndCreatedAtAfter(Long userId, String type, LocalDateTime after);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}
