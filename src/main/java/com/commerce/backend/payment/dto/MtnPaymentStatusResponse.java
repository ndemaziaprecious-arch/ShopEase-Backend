package com.commerce.backend.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MtnPaymentStatusResponse(
        String amount,
        String currency,
        String financialTransactionId,
        String externalId,
        MtnParty payer,
        String status
) {
}