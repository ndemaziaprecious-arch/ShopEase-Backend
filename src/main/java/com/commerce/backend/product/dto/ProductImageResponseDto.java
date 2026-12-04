package com.commerce.backend.product.dto;

import java.time.Instant;
import java.util.UUID;

public record ProductImageResponseDto(
        UUID id,
        String imageUrl,
        int displayOrder,
        boolean primary,
        Instant createdAt
) {}