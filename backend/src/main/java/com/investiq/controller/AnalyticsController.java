package com.investiq.controller;

import com.investiq.config.AuthUser;
import com.investiq.dto.Dto.*;
import com.investiq.service.*;
import com.investiq.market.MarketDataService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AnalyticsController {
    private final DashboardService dashboard;
    private final RiskService risk;
    private final SentimentService sentiment;
    private final OutlookService outlook;
    private final ScannerService scanner;

    public AnalyticsController(DashboardService dashboard, RiskService risk, SentimentService sentiment, OutlookService outlook, ScannerService scanner) {
        this.dashboard = dashboard; this.risk = risk; this.sentiment = sentiment; this.outlook = outlook; this.scanner = scanner;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal AuthUser u) { return dashboard.build(u.id()); }

    @GetMapping("/risk")
    public RiskReport risk(@AuthenticationPrincipal AuthUser u) { return risk.analyze(u.id()); }

    @GetMapping("/sentiment")
    public SentimentResponse sentiment(@AuthenticationPrincipal AuthUser u, @RequestParam(required = false) String q,
                                       @RequestParam(defaultValue = "portfolio") String scope) {
        return q != null && !q.isBlank() ? sentiment.search(q) : "market".equals(scope) ? sentiment.search(null) : sentiment.forPortfolio(u.id());
    }

    @GetMapping("/outlook")
    public OutlookReport outlook(@AuthenticationPrincipal AuthUser u) { return outlook.analyze(u.id()); }

    @PostMapping("/scanner")
    public ScannerResponse scan(@AuthenticationPrincipal AuthUser u, @RequestBody ScannerRequest r) { return scanner.scan(u.id(), r); }
}
