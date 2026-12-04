package com.commerce.backend.delivery.dto;
import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.delivery.entity.DeliveryStatus;
public record DeliveryResponseDto(UUID id, UUID orderId, String orderNumber, String carrier, String trackingCode, DeliveryStatus status, Instant dispatchedAt, Instant deliveredAt, String deliveryNote, Instant updatedAt) { }
