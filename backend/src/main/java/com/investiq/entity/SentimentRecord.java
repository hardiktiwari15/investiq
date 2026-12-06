package com.investiq.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "sentiment_records")
@Getter @Setter @NoArgsConstructor
public class SentimentRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "news_id") private MarketNews news;
    @Column(nullable = false, length = 10) private String label;
    @Column(nullable = false, precision = 6, scale = 3) private BigDecimal score;
    @Column(nullable = false, length = 60) private String method;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
