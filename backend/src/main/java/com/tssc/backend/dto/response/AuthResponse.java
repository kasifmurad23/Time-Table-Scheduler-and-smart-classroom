package com.tssc.backend.dto.response;

public record AuthResponse(String accessToken, long expiresIn, UserResponse user) {
}
