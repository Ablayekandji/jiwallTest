package com.example.jiwalltest.identity.dtos;

import java.time.Instant;

public record LoginResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        CurrentUserDto user
) {
}
