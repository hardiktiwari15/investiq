package com.investiq.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_prices")
@Getter @Setter @NoArgsConstructor
public class StockPrice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30) private String symbol;
    @Column(nullable = false, precision = 19, scale = 4) private BigDecimal price;
    @Column(name = "previous_close", precision = 19, scale = 4) private BigDecimal previousClose;
    private Long volume;
    @Column(length = 10) private String currency;
    @Column(name = "as_of", nullable = false) private LocalDateTime asOf;
    @Column(name = "fetched_at", nullable = false) private LocalDateTime fetchedAt;
    @Column(nullable = false, length = 40) private String source;
}
