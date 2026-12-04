package com.commerce.backend.payment.service.webhook;

import com.commerce.backend.payment.entity.PaymentMethod;

import org.springframework.http.HttpHeaders;

public interface PaymentWebhookVerifier {

    PaymentMethod getProvider();

    boolean verify(
            String rawBody,
            HttpHeaders headers
    );
}