package com.commerce.backend.payment.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentOutbox;
import com.commerce.backend.payment.entity.PaymentOutboxStatus;
import com.commerce.backend.payment.repository.PaymentOutboxRepository;

@Service
public class PaymentOutboxClaimService {

    private final PaymentOutboxRepository outboxRepository;

    public PaymentOutboxClaimService(
            PaymentOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public UUID claimNextPayment() {

        var tasks = outboxRepository.findPendingForUpdate(
                PaymentOutboxStatus.PENDING,
                PageRequest.of(0, 1)
        );

        if (tasks.isEmpty()) {
            return null;
        }

        PaymentOutbox task = tasks.get(0);

        task.setStatus(PaymentOutboxStatus.PROCESSING);
        task.setLockedAt(Instant.now());

        outboxRepository.saveAndFlush(task);

        return task.getId();
    }
}