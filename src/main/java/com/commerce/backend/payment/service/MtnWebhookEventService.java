package com.commerce.backend.payment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.repository.PaymentWebhookEventRepository;

@Service
public class MtnWebhookEventService {

    private final PaymentWebhookEventRepository eventRepository;

    public MtnWebhookEventService(
            PaymentWebhookEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional
    public boolean registerCallback(String externalId) {

        if (externalId == null || externalId.isBlank()) {
            throw new IllegalArgumentException(
                    "MTN transaction reference is required."
            );
        }

        String eventId = "CALLBACK:" + externalId;

        int inserted = eventRepository.registerEvent(
                PaymentMethod.MTN_MOMO.name(),
                eventId,
                externalId
        );

        return inserted == 1;
    }
}