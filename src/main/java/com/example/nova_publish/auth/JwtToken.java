package com.example.nova_publish.auth;

import java.time.Instant;

public record JwtToken(String token, Instant expiresAt) {
}
