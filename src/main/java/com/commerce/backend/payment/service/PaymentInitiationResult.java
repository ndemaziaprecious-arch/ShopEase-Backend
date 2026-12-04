package com.commerce.backend.payment.service;

import com.commerce.backend.payment.entity.PaymentStatus;

public record PaymentInitiationResult(
        String providerReference,
        PaymentStatus status
) {}