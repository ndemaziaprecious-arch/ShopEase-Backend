package com.commerce.backend.payment.dto;

import java.math.BigDecimal;

import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.entity.PaymentStatus;

public record VerifiedPaymentNotification(

        PaymentMethod provider,

        String providerEventId,

        String transactionReference,

        String providerReference,

        PaymentStatus status,

        BigDecimal amount,

        String currency,

        String phoneNumber

) {}