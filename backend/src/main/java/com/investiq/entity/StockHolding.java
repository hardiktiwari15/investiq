package com.investiq.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_holdings")
@Getter @Setter @NoArgsConstructor
public class StockHolding {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") private Portfolio portfolio;
    @Column(nullable = false, length = 30) private String symbol;
    @Column(name = "company_name", length = 160) private String companyName;
    @Column(nullable = false, precision = 19, scale = 4) private BigDecimal quantity;
    @Column(name = "avg_buy_price", nullable = false, precision = 19, scale = 4) private BigDecimal avgBuyPrice;
    @Column(name = "purchase_date", nullable = false) private LocalDate purchaseDate;
    @Column(length = 80) private String sector;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
