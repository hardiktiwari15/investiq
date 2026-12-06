package com.investiq.service;

import com.investiq.config.JwtService;
import com.investiq.dto.Dto.*;
import com.investiq.entity.User;
import com.investiq.exception.ConflictException;
import com.investiq.repository.PortfolioRepository;
import com.investiq.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock PortfolioRepository portfolios;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService("unit-test-secret-unit-test-secret-1234", 60);

    private AuthService svc() { return new AuthService(users, portfolios, encoder, jwt); }

    @Test void registerHashesPasswordAndCreatesPortfolio() {
        when(users.existsByEmail("a@b.com")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(i -> { User u = i.getArgument(0); u.setId(1L); return u; });
        AuthResponse r = svc().register(new RegisterRequest("A@B.com", "password123", "Asha"));
        assertNotNull(r.token());
        verify(users).save(argThat(u -> !u.getPasswordHash().equals("password123") && u.getPasswordHash().startsWith("$2")));
        verify(portfolios).save(any());
    }

    @Test void duplicateEmailRejected() {
        when(users.existsByEmail("a@b.com")).thenReturn(true);
        assertThrows(ConflictException.class, () -> svc().register(new RegisterRequest("a@b.com", "password123", "Asha")));
    }

    @Test void wrongPasswordRejected() {
        User u = new User(); u.setId(1L); u.setEmail("a@b.com"); u.setPasswordHash(encoder.encode("right-password"));
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(u));
        assertThrows(BadCredentialsException.class, () -> svc().login(new LoginRequest("a@b.com", "wrong-password")));
    }

    @Test void unknownEmailRejectedWithSameError() {
        when(users.findByEmail("x@y.com")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class, () -> svc().login(new LoginRequest("x@y.com", "whatever123")));
    }

    @Test void jwtRoundTrip() {
        User u = new User(); u.setId(42L); u.setEmail("a@b.com");
        assertEquals(42L, jwt.parse(jwt.generate(u)).id());
        assertThrows(Exception.class, () -> jwt.parse(jwt.generate(u) + "x"));
    }
}
