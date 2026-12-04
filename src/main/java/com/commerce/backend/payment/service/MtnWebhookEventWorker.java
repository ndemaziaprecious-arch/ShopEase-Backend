package com.commerce.backend.payment.service;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.commerce.backend.payment.entity.PaymentWebhookEvent;

@Component
public class MtnWebhookEventWorker {

    private static final Logger log =
            LoggerFactory.getLogger(MtnWebhookEventWorker.class);

    private static final int MAX_EVENTS_PER_RUN = 10;

    private final MtnWebhookEventClaimService claimService;
    private final MtnWebhookEventProcessingService processingService;

    public MtnWebhookEventWorker(
            MtnWebhookEventClaimService claimService,
            MtnWebhookEventProcessingService processingService) {

        this.claimService = claimService;
        this.processingService = processingService;
    }

    @Scheduled(fixedDelayString =
            "${payment.webhook.worker.interval:5000}")
    public void processPendingEvents() {

        try {

            for (int i = 0; i < MAX_EVENTS_PER_RUN; i++) {

                Optional<PaymentWebhookEvent> claimedEvent;

                // Claim an event from PostgreSQL.
                try {

                    claimedEvent = claimService.claimNextEvent();

                } catch (Exception exception) {

                    log.error(
                            "Could not claim MTN webhook event.",
                            exception
                    );

                    return;
                }

                // No more events available.
                if (claimedEvent.isEmpty()) {
                    return;
                }

                PaymentWebhookEvent event = claimedEvent.get();

                // Process the claimed event.
                try {

                    processingService.processEvent(event);

                } catch (Exception exception) {

                    log.error(
                            "Unexpected error processing webhook event {}",
                            event.getId(),
                            exception
                    );
                }
            }

        } catch (Exception exception) {

            log.error(
                    "Unexpected failure in MTN webhook worker.",
                    exception
            );
        }
    }
}