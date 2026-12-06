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
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @GetMapping("/me")
    public ProfileResponse me(@AuthenticationPrincipal AuthUser u) { return auth.me(u.id()); }

    @PutMapping("/me")
    public ProfileResponse update(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody UpdateProfileRequest r) { return auth.update(u.id(), r); }
}
