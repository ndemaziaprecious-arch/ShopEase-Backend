package com.commerce.backend.cart.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CartResponseDto(
        UUID cartId,
        List<CartItemResponseDto> items,
        Integer totalItems,
        BigDecimal subtotalXaf,
        Instant updatedAt) {
}
