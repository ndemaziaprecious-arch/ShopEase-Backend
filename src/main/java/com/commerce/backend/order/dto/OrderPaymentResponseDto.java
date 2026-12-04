package com.commerce.backend.order.dto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.order.entity.OrderPaymentStatus;
public record OrderPaymentResponseDto(UUID paymentId, UUID orderId, String transactionReference, BigDecimal amountXaf, String phoneNumber, OrderPaymentStatus status, String failureReason, Instant createdAt, Instant completedAt) { }
