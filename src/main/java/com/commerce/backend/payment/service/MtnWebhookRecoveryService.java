package com.commerce.backend.payment.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.WebhookProcessingStatus;
import com.commerce.backend.payment.repository.PaymentWebhookEventRepository;

@Service
public class MtnWebhookRecoveryService {

    private static final Logger log =
            LoggerFactory.getLogger(MtnWebhookRecoveryService.class);

    private static final int MAX_ATTEMPTS = 5;

    private final PaymentWebhookEventRepository eventRepository;

    public MtnWebhookRecoveryService(
            PaymentWebhookEventRepository eventRepository) {

        this.eventRepository = eventRepository;
    }

    @Transactional
    public int recoverAbandonedEvents() {

        Instant cutoff = Instant.now().minus(5, ChronoUnit.MINUTES);

        // 1. Return abandoned processing events to the queue.
        int recovered = eventRepository.recoverAbandonedEvents(
                WebhookProcessingStatus.PROCESSING,
                WebhookProcessingStatus.RECEIVED,
                "Processing interrupted. Event returned to queue for reconciliation.",
                cutoff
        );

        // 2. Mark events that exhausted all five attempts as FAILED.
        int exhausted = eventRepository.markExhaustedEvents(
                WebhookProcessingStatus.RECEIVED,
                WebhookProcessingStatus.FAILED,
                "Maximum webhook processing attempts exceeded.",
                MAX_ATTEMPTS
        );

        if (exhausted > 0) {
            log.warn(
                    "Marked {} MTN webhook events as FAILED after exhausting retries.",
                    exhausted
            );
        }

        return recovered;
    }
}