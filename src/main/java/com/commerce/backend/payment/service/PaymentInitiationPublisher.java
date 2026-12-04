package com.commerce.backend.payment.service;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.commerce.backend.payment.event.PaymentInitiationEvent;

@Component
public class PaymentInitiationPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public PaymentInitiationPublisher(
            ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(UUID paymentId) {

        eventPublisher.publishEvent(
                new PaymentInitiationEvent(paymentId)
        );
    }
}