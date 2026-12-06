package com.investiq.service;

import com.investiq.config.JwtService;
import com.investiq.dto.Dto.*;
import com.investiq.entity.Portfolio;
import com.investiq.entity.User;
import com.investiq.exception.BadRequestException;
import com.investiq.exception.ConflictException;
import com.investiq.exception.ResourceNotFoundException;
import com.investiq.repository.PortfolioRepository;
import com.investiq.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final PortfolioRepository portfolios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PortfolioRepository portfolios, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.portfolios = portfolios; this.encoder = encoder; this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) throw new ConflictException("An account with this email already exists");
        User u = new User();
        u.setEmail(email);
        u.setFullName(req.fullName().trim());
        u.setPasswordHash(encoder.encode(req.password()));
        u = users.save(u);
        Portfolio p = new Portfolio();
        p.setUser(u);
        p.setName("My Portfolio");
        portfolios.save(p);
        return new AuthResponse(jwt.generate(u), profile(u));
    }

    public AuthResponse login(LoginRequest req) {
        User u = users.findByEmail(req.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new BadCredentialsException("bad credentials"));
        if (!encoder.matches(req.password(), u.getPasswordHash())) throw new BadCredentialsException("bad credentials");
        return new AuthResponse(jwt.generate(u), profile(u));
    }

    public ProfileResponse me(Long userId) { return profile(find(userId)); }

    @Transactional
    public ProfileResponse update(Long userId, UpdateProfileRequest req) {
        User u = find(userId);
        u.setFullName(req.fullName().trim());
        if (req.lossAlertThresholdPct() != null) u.setLossAlertThresholdPct(req.lossAlertThresholdPct());
        if (req.newPassword() != null && !req.newPassword().isBlank()) {
            if (req.currentPassword() == null || !encoder.matches(req.currentPassword(), u.getPasswordHash())) {
                throw new BadRequestException("Current password is incorrect");
            }
            u.setPasswordHash(encoder.encode(req.newPassword()));
        }
        return profile(users.save(u));
    }

    private User find(Long id) { return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found")); }

    private ProfileResponse profile(User u) {
        return new ProfileResponse(u.getId(), u.getEmail(), u.getFullName(), u.getLossAlertThresholdPct());
    }
}
