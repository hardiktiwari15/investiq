package com.investiq.config;

/** Authenticated principal placed in the SecurityContext by JwtAuthFilter. */
public record AuthUser(Long id, String email) {}
