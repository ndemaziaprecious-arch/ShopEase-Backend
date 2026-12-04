package com.commerce.backend.order.dto;
import java.math.BigDecimal;
import java.util.UUID;
public record OrderItemResponseDto(UUID id, UUID productId, UUID sellerId, String productName, String sku, BigDecimal unitPriceXaf, int quantity, BigDecimal lineTotalXaf) { }
