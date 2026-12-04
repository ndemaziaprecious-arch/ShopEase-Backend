package com.commerce.backend.payment.service.gateway;

public record PaymentInitiationResult(
        String providerReference,
        String status
) {}