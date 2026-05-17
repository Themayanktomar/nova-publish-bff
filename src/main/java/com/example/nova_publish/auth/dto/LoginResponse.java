package com.example.nova_publish.auth.dto;

import java.time.Instant;

public record LoginResponse(
        String token,
        String tokenType,
        Instant expiresAt,
        Instant issuedAt) {
}
