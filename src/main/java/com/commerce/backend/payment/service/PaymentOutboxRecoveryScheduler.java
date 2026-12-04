package com.commerce.backend.payment.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.repository.PaymentOutboxRepository;

@Component
public class PaymentOutboxRecoveryScheduler {

    private final PaymentOutboxRepository outboxRepository;

    public PaymentOutboxRecoveryScheduler(
            PaymentOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void recoverAbandonedTasks() {

        Instant cutoff = Instant.now().minus(5, ChronoUnit.MINUTES);

        int recovered = outboxRepository.markAbandonedTasks(cutoff);

        if (recovered > 0) {
            System.out.println(
                    recovered + " abandoned payment tasks require reconciliation."
            );
        }
    }
}