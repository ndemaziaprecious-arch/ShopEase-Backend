package com.commerce.backend.payment.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentWebhookEvent;
import com.commerce.backend.payment.entity.WebhookProcessingStatus;
import com.commerce.backend.payment.repository.PaymentWebhookEventRepository;

@Service
public class MtnWebhookEventStatusService {

    private final PaymentWebhookEventRepository eventRepository;

    public MtnWebhookEventStatusService(
            PaymentWebhookEventRepository eventRepository) {

        this.eventRepository = eventRepository;
    }

    @Transactional
    public void updateStatus(
            UUID eventId,
            WebhookProcessingStatus status,
            String failureReason) {

        if (eventId == null) {
            throw new IllegalArgumentException(
                    "Webhook event ID cannot be null."
            );
        }

        if (status == null) {
            throw new IllegalArgumentException(
                    "Webhook processing status cannot be null."
            );
        }

        PaymentWebhookEvent event = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Webhook event not found."
                ));

        event.setProcessingStatus(status);
        event.setProcessingStartedAt(null);

        if (status == WebhookProcessingStatus.PROCESSED) {

            event.setProcessedAt(Instant.now());
            event.setFailureReason(null);

        } else {

            event.setProcessedAt(null);
            event.setFailureReason(failureReason);
        }

        eventRepository.save(event);
    }
}