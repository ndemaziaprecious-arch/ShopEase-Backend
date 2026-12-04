package com.commerce.backend.payment.dto;

import java.time.Instant;
import java.util.UUID;

import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.entity.PaymentStatus;

public record PaymentResponseDto(

        UUID id,

        UUID subscriptionId,

        PaymentMethod paymentMethod,

        Long amountXaf,

        String phoneNumber,

        PaymentStatus status,

        String transactionReference,

        String providerReference,

        String failureReason,

        Instant createdAt,

        Instant completedAt

) {}