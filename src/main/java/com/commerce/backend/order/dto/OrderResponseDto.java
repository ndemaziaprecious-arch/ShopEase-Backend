package com.commerce.backend.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.commerce.backend.order.entity.OrderPaymentMethod;
import com.commerce.backend.order.entity.OrderStatus;

public record OrderResponseDto(
    UUID id, String orderNumber, OrderStatus status, OrderPaymentMethod paymentMethod,
    BigDecimal subtotalXaf, BigDecimal shippingFeeXaf, BigDecimal totalXaf,
    String recipientName, String recipientPhone, String addressLine1, String addressLine2,
    String city, String region, String country, String deliveryNote,
    List<OrderItemResponseDto> items, Instant createdAt, Instant updatedAt
) { }
