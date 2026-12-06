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
public class WatchAlertController {
    private final WatchlistService watchlist;
    private final AlertService alerts;
    private final NotificationService notifications;

    public WatchAlertController(WatchlistService watchlist, AlertService alerts, NotificationService notifications) {
        this.watchlist = watchlist; this.alerts = alerts; this.notifications = notifications;
    }

    @GetMapping("/watchlist")
    public List<WatchlistView> watchlist(@AuthenticationPrincipal AuthUser u) { return watchlist.list(u.id()); }

    @PostMapping("/watchlist") @ResponseStatus(HttpStatus.CREATED)
    public WatchlistView addWatch(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody WatchlistRequest r) { return watchlist.add(u.id(), r); }

    @PutMapping("/watchlist/{id}/target")
    public WatchlistView target(@AuthenticationPrincipal AuthUser u, @PathVariable Long id, @RequestBody Map<String, BigDecimal> body) {
        return watchlist.setTarget(u.id(), id, body.get("targetPrice"));
    }

    @DeleteMapping("/watchlist/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeWatch(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) { watchlist.remove(u.id(), id); }

    @GetMapping("/alerts")
    public List<AlertView> alerts(@AuthenticationPrincipal AuthUser u) { return alerts.list(u.id()); }

    @PostMapping("/alerts") @ResponseStatus(HttpStatus.CREATED)
    public AlertView createAlert(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody AlertRequest r) { return alerts.create(u.id(), r); }

    @DeleteMapping("/alerts/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAlert(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) { alerts.delete(u.id(), id); }

    @PostMapping("/alerts/evaluate")
    public Map<String, Integer> evaluate(@AuthenticationPrincipal AuthUser u) { return Map.of("created", alerts.evaluate(u.id())); }

    @GetMapping("/notifications")
    public List<NotificationView> notifications(@AuthenticationPrincipal AuthUser u) { return notifications.list(u.id()); }

    @PostMapping("/notifications/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) { notifications.markRead(u.id(), id); }

    @PostMapping("/notifications/read-all") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(@AuthenticationPrincipal AuthUser u) { notifications.markAllRead(u.id()); }
}
