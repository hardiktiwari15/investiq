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
@RequestMapping("/api/market")
public class MarketController {
    private final MarketDataService market;
    public MarketController(MarketDataService market) { this.market = market; }

    @GetMapping("/quote/{symbol}")
    public QuoteView quote(@PathVariable String symbol) { return market.quoteOrThrow(symbol); }

    @GetMapping("/history/{symbol}")
    public List<Candle> history(@PathVariable String symbol) { return market.history(symbol); }
}
