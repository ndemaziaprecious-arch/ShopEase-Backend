package com.commerce.backend.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MtnPaymentCallbackRequest(
        String externalId
) {
}