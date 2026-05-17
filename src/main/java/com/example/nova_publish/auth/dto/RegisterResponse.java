package com.example.nova_publish.auth.dto;

public record RegisterResponse(
        Long userId,
        String email,
        String message) {
}
