package com.commerce.backend.payment.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class MtnWebhookAsyncService {

    private static final Logger log =
            LoggerFactory.getLogger(MtnWebhookAsyncService.class);

    private final PaymentReconciliationService reconciliationService;

    public MtnWebhookAsyncService(
            PaymentReconciliationService reconciliationService
    ) {
        this.reconciliationService = reconciliationService;
    }

    @Async("paymentWebhookExecutor")
    public void processCallback(UUID paymentId) {

        try {

            log.info(
                "Starting asynchronous MTN payment reconciliation: {}",
                paymentId
            );

            reconciliationService.reconcilePayment(paymentId);

            log.info(
                "MTN payment reconciliation completed: {}",
                paymentId
            );

        } catch (Exception exception) {

            log.error(
                "MTN payment reconciliation failed for payment {}",
                paymentId,
                exception
            );
        }
    }
}