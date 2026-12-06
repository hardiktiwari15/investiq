package com.investiq.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** All request/response DTOs, grouped to keep the project small and easy to read. */
public final class Dto {
    private Dto() {}

    // ---------- Auth ----------
    public record RegisterRequest(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password,
            @NotBlank @Size(max = 120) String fullName) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, ProfileResponse user) {}
    public record ProfileResponse(Long id, String email, String fullName, BigDecimal lossAlertThresholdPct) {}
    public record UpdateProfileRequest(
            @NotBlank @Size(max = 120) String fullName,
            @DecimalMin("0.5") @DecimalMax("90") BigDecimal lossAlertThresholdPct,
            String currentPassword,
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String newPassword) {}

    // ---------- Portfolio ----------
    public record HoldingRequest(
            @NotBlank @Size(max = 30) String symbol,
            @Size(max = 160) String companyName,
            @NotNull @DecimalMin(value = "0.0001", message = "Quantity must be greater than 0") BigDecimal quantity,
            @NotNull @DecimalMin(value = "0.0001", message = "Average buying price must be greater than 0") BigDecimal avgBuyPrice,
            @NotNull @PastOrPresent(message = "Purchase date cannot be in the future") LocalDate purchaseDate,
            @Size(max = 80) String sector) {}

    public record HoldingView(Long id, String symbol, String companyName, String sector, BigDecimal quantity,
                              BigDecimal avgBuyPrice, LocalDate purchaseDate, BigDecimal invested,
                              BigDecimal currentPrice, BigDecimal currentValue, BigDecimal profitLoss,
                              BigDecimal returnPct, BigDecimal dayChangePct, LocalDateTime priceAsOf,
                              String priceStatus) {}

    public record PortfolioSummary(BigDecimal totalInvestment, BigDecimal currentValue, BigDecimal profitLoss,
                                   BigDecimal returnPct, int stockCount, int pricedCount, int unpricedCount,
                                   LocalDateTime pricesAsOf, String priceNote, List<HoldingView> holdings) {}

    public record CsvRowPreview(int rowNumber, boolean valid, List<String> errors, HoldingRequest data) {}
    public record CsvPreview(List<String> missingColumns, int validCount, int invalidCount, List<CsvRowPreview> rows) {}
    public record ImportRequest(@NotNull List<HoldingRequest> rows) {}
    public record ImportReport(int imported, int rejected, List<String> errors) {}

    // ---------- Market ----------
    public record Candle(LocalDate date, double open, double high, double low, double close, long volume) {}
    public record QuoteView(String symbol, String companyName, String exchange, String currency, BigDecimal price,
                            BigDecimal previousClose, BigDecimal changePct, Long volume, BigDecimal fiftyTwoWeekHigh,
                            BigDecimal fiftyTwoWeekLow, LocalDateTime asOf, String status, String source) {}

    // ---------- Watchlist / alerts ----------
    public record WatchlistRequest(@NotBlank @Size(max = 30) String symbol, @Size(max = 160) String companyName,
                                   @DecimalMin("0.0001") BigDecimal targetPrice) {}
    public record WatchlistView(Long id, String symbol, String companyName, BigDecimal targetPrice,
                                BigDecimal price, BigDecimal changePct, BigDecimal distanceToTargetPct,
                                LocalDateTime priceAsOf, String priceStatus) {}
    public record AlertRequest(@NotBlank @Size(max = 30) String symbol,
                               @NotNull @DecimalMin("0.0001") BigDecimal targetPrice,
                               @NotBlank @Pattern(regexp = "ABOVE|BELOW", message = "Direction must be ABOVE or BELOW") String direction) {}
    public record AlertView(Long id, String symbol, BigDecimal targetPrice, String direction, boolean active,
                            LocalDateTime triggeredAt, LocalDateTime createdAt) {}
    public record NotificationView(Long id, String type, String message, boolean read, LocalDateTime createdAt) {}

    // ---------- Risk ----------
    public record RiskComponent(String name, double rawValue, String rawLabel, double score, double weight, String explanation) {}
    public record StockRisk(String symbol, String sector, double weightPct, Double volatilityPct, Double maxDrawdownPct,
                            Double beta, String level, Double riskContributionPct) {}
    public record RiskReport(Integer score, String category, Double diversificationScore, Double portfolioVolatilityPct,
                             Double portfolioMaxDrawdownPct, Double portfolioBeta, List<RiskComponent> components,
                             List<StockRisk> stocks, Map<String, Double> sectorExposurePct, List<String> explanation,
                             List<String> dataNotes, LocalDateTime asOf) {}

    // ---------- Sentiment ----------
    public record NewsItem(Long id, String title, String description, String source, String url,
                           LocalDateTime publishedAt, String sentiment, double sentimentScore) {}
    public record SentimentDay(LocalDate date, int positive, int negative, int neutral, double avgScore) {}
    public record SentimentResponse(List<NewsItem> articles, Map<String, Integer> distribution, double avgScore,
                                    String trend, List<SentimentDay> history, LocalDateTime lastUpdated,
                                    String method, String warning) {}

    // ---------- Outlook ----------
    public record Scenario(String name, double weightPct, List<String> factors) {}
    public record OutlookReport(List<Scenario> scenarios, double compositeSignal, List<String> signals,
                                String disclaimer, String method, LocalDateTime asOf, List<String> dataNotes) {}

    // ---------- Scanner ----------
    public record ScannerRequest(List<String> symbols, Double rsiMin, Double rsiMax, String crossover,
                                 Double volumeRatioMin, Double within52wHighPct, Double within52wLowPct,
                                 Double perf1mMin, Double perf1mMax) {}
    public record ScannerRow(String symbol, Double price, Double rsi14, Double sma20, Double sma50, String crossover,
                             Double volumeRatio, Double pctFrom52wHigh, Double pctFrom52wLow, Double perf1mPct,
                             LocalDateTime asOf) {}
    public record ScannerResponse(List<ScannerRow> rows, String universe, List<String> failedSymbols) {}

    // ---------- Dashboard ----------
    public record AllocationSlice(String name, double value, double pct) {}
    public record PerformancePoint(LocalDate date, double value, double invested) {}
    public record DashboardResponse(PortfolioSummary summary, RiskReport risk, List<HoldingView> topPerformers,
                                    List<HoldingView> worstPerformers, List<AllocationSlice> allocation,
                                    List<AllocationSlice> sectors, List<PerformancePoint> performance,
                                    SentimentResponse sentiment, List<AlertView> activeAlerts,
                                    long unreadNotifications, List<String> warnings) {}
}
