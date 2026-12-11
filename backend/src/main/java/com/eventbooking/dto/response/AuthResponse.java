package com.eventbooking.dto.response;

public record AuthResponse(
        String tokenType,
        String accessToken,
        long expiresInMs,
        UserResponse user
) {
}
