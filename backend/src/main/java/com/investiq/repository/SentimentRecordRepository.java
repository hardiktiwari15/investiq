package com.investiq.repository;

import com.investiq.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface SentimentRecordRepository extends JpaRepository<SentimentRecord, Long> {
    List<SentimentRecord> findByNewsIdIn(Collection<Long> newsIds);
}
