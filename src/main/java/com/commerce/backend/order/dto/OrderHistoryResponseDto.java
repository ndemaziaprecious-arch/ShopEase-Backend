package com.commerce.backend.order.dto;
import java.time.Instant;
import com.commerce.backend.order.entity.OrderStatus;
public record OrderHistoryResponseDto(OrderStatus previousStatus, OrderStatus newStatus, String note, Instant createdAt) { }
