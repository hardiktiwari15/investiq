package com.investiq.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "price_alerts")
@Getter @Setter @NoArgsConstructor
public class PriceAlert {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(nullable = false, length = 30) private String symbol;
    @Column(name = "target_price", nullable = false, precision = 19, scale = 4) private BigDecimal targetPrice;
    @Column(nullable = false, length = 10) private String direction;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "triggered_at") private LocalDateTime triggeredAt;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
