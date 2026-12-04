package com.commerce.backend.auth.dto;

import java.time.Instant;
import java.util.UUID;

public record UserSessionResponseDto(
        UUID sessionId,
        Instant createdAt,
        Instant expiresAt
) {}