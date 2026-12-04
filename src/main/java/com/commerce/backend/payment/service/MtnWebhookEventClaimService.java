package com.commerce.backend.payment.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentWebhookEvent;
import com.commerce.backend.payment.entity.WebhookProcessingStatus;
import com.commerce.backend.payment.repository.PaymentWebhookEventRepository;

@Service
public class MtnWebhookEventClaimService {

    private static final int MAX_ATTEMPTS = 5;

    private final PaymentWebhookEventRepository eventRepository;

    public MtnWebhookEventClaimService(
            PaymentWebhookEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional
    public Optional<PaymentWebhookEvent> claimNextEvent() {

        var events = eventRepository.findNextEventsForUpdate(
                WebhookProcessingStatus.RECEIVED,
                MAX_ATTEMPTS,
                PageRequest.of(0, 1)
        );

        if (events.isEmpty()) {
            return Optional.empty();
        }

        PaymentWebhookEvent event = events.get(0);

        event.setProcessingStatus(WebhookProcessingStatus.PROCESSING);
        event.setProcessingStartedAt(Instant.now());
        event.setAttempts(event.getAttempts() + 1);

        eventRepository.saveAndFlush(event);

        return Optional.of(event);
    }
}