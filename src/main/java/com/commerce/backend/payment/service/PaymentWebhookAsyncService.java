package com.commerce.backend.payment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.commerce.backend.payment.dto.VerifiedPaymentNotification;

@Service
public class PaymentWebhookAsyncService {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentWebhookAsyncService.class);

    private final PaymentConfirmationService confirmationService;

    public PaymentWebhookAsyncService(
            PaymentConfirmationService confirmationService
    ) {
        this.confirmationService = confirmationService;
    }

    @Async("paymentWebhookExecutor")
    public void processNotification(
            VerifiedPaymentNotification notification
    ) {

        try {

            confirmationService.confirmPayment(notification);

            log.info(
                "Payment webhook processed successfully. Provider: {}, Event: {}",
                notification.provider(),
                notification.providerEventId()
            );

        } catch (Exception exception) {

            log.error(
                "Payment webhook processing failed. Provider: {}, Event: {}",
                notification.provider(),
                notification.providerEventId(),
                exception
            );
        }
    }
}