package com.commerce.backend.payment.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentOutbox;
import com.commerce.backend.payment.entity.PaymentOutboxStatus;
import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.repository.PaymentOutboxRepository;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Service
public class PaymentOutboxProcessingService {

    private final PaymentOutboxRepository outboxRepository;
    private final PaymentTransactionRepository paymentRepository;

    public PaymentOutboxProcessingService(
            PaymentOutboxRepository outboxRepository,
            PaymentTransactionRepository paymentRepository) {

        this.outboxRepository = outboxRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public void markCompleted(
            UUID outboxId,
            UUID paymentId,
            PaymentInitiationResult result) {

        PaymentOutbox outbox = outboxRepository.findById(outboxId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment outbox task not found"));

        var payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment transaction not found"));

        if (outbox.getStatus() != PaymentOutboxStatus.PROCESSING) {
            return;
        }

        payment.setProviderReference(result.providerReference());
        payment.setStatus(result.status());

        outbox.setStatus(PaymentOutboxStatus.COMPLETED);
        outbox.setLockedAt(null);
        outbox.setLastError(null);

        paymentRepository.save(payment);
        outboxRepository.save(outbox);
    }

    @Transactional
    public void markFailed(UUID outboxId, Exception exception) {

        PaymentOutbox outbox = outboxRepository.findById(outboxId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment outbox task not found"));

        if (outbox.getStatus() != PaymentOutboxStatus.PROCESSING) {
            return;
        }

        String error = exception.getMessage();

        if (error == null || error.isBlank()) {
            error = exception.getClass().getSimpleName();
        }

        if (error.length() > 2000) {
            error = error.substring(0, 2000);
        }

        outbox.setAttempts(outbox.getAttempts() + 1);
        outbox.setStatus(PaymentOutboxStatus.FAILED);
        outbox.setLockedAt(null);
        outbox.setLastError(
                "Initiation outcome may be unknown. Reconciliation required: "
                        + error);

        outboxRepository.save(outbox);
    }
}