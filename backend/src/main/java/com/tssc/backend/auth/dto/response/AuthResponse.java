package com.tssc.backend.auth.dto.response;

public record AuthResponse(String accessToken, long expiresIn, UserResponse user) {
}
