package com.commerce.backend.product.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.commerce.backend.product.entity.ProductOwnerType;
import com.commerce.backend.product.entity.ProductStatus;

public record ProductResponseDto(

        UUID id,
        String name,
        String slug,
        String sku,
        String description,
        BigDecimal priceXaf,
        BigDecimal compareAtPriceXaf,
        ProductOwnerType ownerType,
        UUID sellerId,
        UUID categoryId,
        String categoryName,
        String categorySlug,
        ProductStatus status,
        Instant createdAt,
        Instant updatedAt,
        String rejectionReason

) {
}