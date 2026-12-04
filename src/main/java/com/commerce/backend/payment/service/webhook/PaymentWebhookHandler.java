package com.commerce.backend.payment.service.webhook;

import org.springframework.http.HttpHeaders;

import com.commerce.backend.payment.dto.VerifiedPaymentNotification;
import com.commerce.backend.payment.entity.PaymentMethod;

public interface PaymentWebhookHandler {

    PaymentMethod getProvider();

    VerifiedPaymentNotification verifyAndParse(
            String rawBody,
            HttpHeaders headers
    );
}