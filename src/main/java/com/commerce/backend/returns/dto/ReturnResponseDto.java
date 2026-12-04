package com.commerce.backend.returns.dto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.returns.entity.ReturnStatus;
public record ReturnResponseDto(UUID id, UUID orderId, String orderNumber, String reason, ReturnStatus status, String adminNote, BigDecimal refundAmountXaf, String refundStatus, String refundReference, Instant requestedAt, Instant reviewedAt) { }
