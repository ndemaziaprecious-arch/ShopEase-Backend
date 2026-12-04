package com.commerce.backend.payment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentOutbox;
import com.commerce.backend.payment.entity.PaymentOutboxStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.repository.PaymentOutboxRepository;

@Service
public class PaymentOutboxService {

    private final PaymentOutboxRepository outboxRepository;

    public PaymentOutboxService(
            PaymentOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public void enqueue(PaymentTransaction payment) {

        if (outboxRepository.existsByPayment_Id(payment.getId())) {
            return;
        }

        PaymentOutbox outbox = new PaymentOutbox();

        outbox.setPayment(payment);
        outbox.setStatus(PaymentOutboxStatus.PENDING);
        outbox.setAttempts(0);

        outboxRepository.save(outbox);
    }
}