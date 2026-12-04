package com.commerce.backend.cart.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponseDto(
        UUID cartItemId,
        UUID productId,
        String productName,
        String productSlug,
        String primaryImageUrl,
        BigDecimal unitPriceXaf,
        Integer quantity,
        BigDecimal lineTotalXaf) {
}
