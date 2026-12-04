package com.commerce.backend.payment.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.entity.PaymentWebhookEvent;
import com.commerce.backend.payment.entity.WebhookProcessingStatus;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Service
public class MtnWebhookEventProcessingService {

    private static final Logger log =
            LoggerFactory.getLogger(MtnWebhookEventProcessingService.class);

    private static final int MAX_ATTEMPTS = 5;

    private final PaymentTransactionRepository paymentRepository;
    private final PaymentReconciliationService reconciliationService;
    private final MtnWebhookEventStatusService statusService;

    public MtnWebhookEventProcessingService(
            PaymentTransactionRepository paymentRepository,
            PaymentReconciliationService reconciliationService,
            MtnWebhookEventStatusService statusService) {

        this.paymentRepository = paymentRepository;
        this.reconciliationService = reconciliationService;
        this.statusService = statusService;
    }

    public void processEvent(PaymentWebhookEvent event) {

        // Protect against null events.
        if (event == null || event.getId() == null) {
            log.error("Cannot process a null MTN webhook event.");
            return;
        }

        UUID eventId = event.getId();

        try {

            // Validate transaction reference.
            String transactionReference =
                    event.getTransactionReference();

            if (transactionReference == null
                    || transactionReference.isBlank()) {

                throw new IllegalArgumentException(
                        "Webhook transaction reference is missing."
                );
            }

            // Find the corresponding ShopEase payment.
            PaymentTransaction payment = paymentRepository
                    .findByTransactionReference(transactionReference)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Payment transaction not found."
                    ));

            // Verify payment provider.
            if (payment.getPaymentMethod() != event.getProvider()) {

                throw new IllegalArgumentException(
                        "Webhook provider does not match payment provider."
                );
            }

            // Independently verify payment status with MTN.
            reconciliationService.reconcilePayment(payment.getId());

            // Mark event as processed.
            statusService.updateStatus(
                    eventId,
                    WebhookProcessingStatus.PROCESSED,
                    null
            );

        } catch (IllegalArgumentException exception) {

            // Invalid events should not be retried automatically.
            log.error(
                    "Invalid MTN webhook event: {}",
                    eventId,
                    exception
            );

            statusService.updateStatus(
                    eventId,
                    WebhookProcessingStatus.FAILED,
                    exception.getMessage()
            );

        } catch (Exception exception) {

            log.error(
                    "Error processing MTN webhook event: {}",
                    eventId,
                    exception
            );

            // Retry temporary failures up to five attempts.
            WebhookProcessingStatus nextStatus =
                    event.getAttempts() < MAX_ATTEMPTS
                            ? WebhookProcessingStatus.RECEIVED
                            : WebhookProcessingStatus.FAILED;

            statusService.updateStatus(
                    eventId,
                    nextStatus,
                    exception.getMessage()
            );
        }
    }
}