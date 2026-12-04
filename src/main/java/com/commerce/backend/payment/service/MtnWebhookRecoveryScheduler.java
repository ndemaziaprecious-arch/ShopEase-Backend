package com.commerce.backend.payment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MtnWebhookRecoveryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(MtnWebhookRecoveryScheduler.class);

    private final MtnWebhookRecoveryService recoveryService;

    public MtnWebhookRecoveryScheduler(
            MtnWebhookRecoveryService recoveryService) {

        this.recoveryService = recoveryService;
    }

    @Scheduled(fixedDelay = 60000)
    public void recoverAbandonedEvents() {

        try {

            int recovered = recoveryService.recoverAbandonedEvents();

            if (recovered > 0) {
                log.warn(
                        "Recovered {} abandoned MTN webhook events.",
                        recovered
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to recover abandoned MTN webhook events.",
                    exception
            );
        }
    }
}