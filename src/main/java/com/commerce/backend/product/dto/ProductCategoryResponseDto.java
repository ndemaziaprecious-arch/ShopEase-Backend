package com.commerce.backend.product.dto;

import java.time.Instant;
import java.util.UUID;

public record ProductCategoryResponseDto(
        UUID id,
        String name,
        String slug,
        String description,
        UUID parentCategoryId,
        String parentCategoryName,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}