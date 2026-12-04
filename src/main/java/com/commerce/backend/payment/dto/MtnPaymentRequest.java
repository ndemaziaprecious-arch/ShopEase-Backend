package com.commerce.backend.payment.dto;

public record MtnPaymentRequest(
        String amount,
        String currency,
        String externalId,
        MtnParty payer,
        String payerMessage,
        String payeeNote
) {
}