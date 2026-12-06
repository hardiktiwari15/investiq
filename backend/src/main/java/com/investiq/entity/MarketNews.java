package com.investiq.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "market_news")
@Getter @Setter @NoArgsConstructor
public class MarketNews {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "query_key", nullable = false, length = 120) private String queryKey;
    @Column(nullable = false, length = 500) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(length = 160) private String source;
    @Column(nullable = false, length = 700) private String url;
    @Column(name = "published_at", nullable = false) private LocalDateTime publishedAt;
    @Column(name = "fetched_at", nullable = false) private LocalDateTime fetchedAt;
}
