package com.commerce.backend.payment.service;

import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.commerce.backend.payment.entity.PaymentOutbox;
import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.repository.PaymentOutboxRepository;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Component
public class PaymentOutboxWorker {

    private final PaymentOutboxClaimService claimService;
    private final PaymentOutboxRepository outboxRepository;
    private final PaymentTransactionRepository paymentRepository;
    private final PaymentOutboxProcessingService processingService;
    private final PaymentGatewayFactory gatewayFactory;

    public PaymentOutboxWorker(
            PaymentOutboxClaimService claimService,
            PaymentOutboxRepository outboxRepository,
            PaymentTransactionRepository paymentRepository,
            PaymentOutboxProcessingService processingService,
            PaymentGatewayFactory gatewayFactory) {

        this.claimService = claimService;
        this.outboxRepository = outboxRepository;
        this.paymentRepository = paymentRepository;
        this.processingService = processingService;
        this.gatewayFactory = gatewayFactory;
    }

    @Scheduled(fixedDelayString = "${payment.outbox.interval:10000}")
    public void processPendingTasks() {

        // Process at most 10 tasks during each scheduled execution.
        for (int i = 0; i < 10; i++) {

            UUID outboxId = claimService.claimNextPayment();

            if (outboxId == null) {
                break;
            }

            processTask(outboxId);
        }
    }

    private void processTask(UUID outboxId) {

        try {
            PaymentOutbox outbox = outboxRepository.findById(outboxId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Payment outbox task not found"));

            UUID paymentId = outbox.getPayment().getId();

            PaymentTransaction payment = paymentRepository.findById(paymentId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Payment transaction not found"));

            var gateway = gatewayFactory.getGateway(
                    payment.getPaymentMethod());

            PaymentInitiationResult result =
                    gateway.initiatePayment(payment);

            processingService.markCompleted(
                    outboxId,
                    paymentId,
                    result);

        } catch (Exception exception) {

            processingService.markFailed(outboxId, exception);

            System.err.println(
                    "Payment outbox task failed: "
                            + outboxId
                            + " - "
                            + exception.getMessage());
        }
    }
}