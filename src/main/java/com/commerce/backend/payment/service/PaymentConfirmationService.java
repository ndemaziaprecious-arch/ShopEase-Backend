package com.commerce.backend.payment.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.payment.dto.VerifiedPaymentNotification;
import com.commerce.backend.payment.entity.*;
import com.commerce.backend.payment.repository.*;
import com.commerce.backend.seller.entity.SellerSubscription;
import com.commerce.backend.seller.entity.SellerSubscriptionStatus;
import com.commerce.backend.seller.repository.SellerSubscriptionRepository;
import com.commerce.backend.user.service.UserService;

@Service
public class PaymentConfirmationService {

    private final PaymentTransactionRepository paymentRepository;
    private final PaymentWebhookEventRepository webhookRepository;
    private final SellerSubscriptionRepository subscriptionRepository;
    private final UserService userService;

    public PaymentConfirmationService(
            PaymentTransactionRepository paymentRepository,
            PaymentWebhookEventRepository webhookRepository,
            SellerSubscriptionRepository subscriptionRepository,
            UserService userService) {

        this.paymentRepository = paymentRepository;
        this.webhookRepository = webhookRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.userService = userService;
    }

    @Transactional(rollbackFor = Exception.class)
    public void confirmPayment(
            VerifiedPaymentNotification notification) {

        if (notification == null
                || notification.provider() == null
                || notification.providerEventId() == null
                || notification.providerEventId().isBlank()
                || notification.transactionReference() == null
                || notification.transactionReference().isBlank()
                || notification.status() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment notification."
            );
        }

        // Step 1: Register event atomically.
        int inserted = webhookRepository.registerEvent(
                notification.provider().name(),
                notification.providerEventId(),
                notification.transactionReference()
        );

        // Duplicate event: do not process it again.
        if (inserted == 0) {
            return;
        }

        // Step 2: Mark event as PROCESSING.
        updateWebhookStatus(
                notification,
                WebhookProcessingStatus.PROCESSING,
                null
        );

        // Step 3: Lock payment transaction.
        PaymentTransaction payment = paymentRepository
                .findByReferenceForUpdate(
                        notification.transactionReference())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment transaction not found."
                ));

        // Step 4: Verify provider.
        if (payment.getPaymentMethod() != notification.provider()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment provider mismatch."
            );
        }

        // Step 5: Verify amount and currency.
        if (notification.amount() == null
                || notification.amount().compareTo(
                        java.math.BigDecimal.valueOf(
                                payment.getAmountXaf())) != 0
                || !"XAF".equalsIgnoreCase(notification.currency())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount or currency mismatch."
            );
        }

        // Step 6: Verify phone number.
        if (payment.getPhoneNumber() == null
                || notification.phoneNumber() == null
                || !payment.getPhoneNumber().equals(
                        notification.phoneNumber())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment phone number mismatch."
            );
        }

        // Step 7: Verify provider reference.
        if (notification.providerReference() == null
                || notification.providerReference().isBlank()
                || payment.getProviderReference() == null
                || payment.getProviderReference().isBlank()
                || !payment.getProviderReference().equals(
                        notification.providerReference())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provider reference mismatch."
            );
        }

        // Step 8: Handle repeated status notifications.
        if (payment.getStatus() == notification.status()) {

            updateWebhookStatus(
                    notification,
                    WebhookProcessingStatus.PROCESSED,
                    Instant.now()
            );

            return;
        }

        // Step 9: Validate status transition.
        if (!payment.getStatus().canTransitionTo(
                notification.status())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid payment status transition from "
                            + payment.getStatus()
                            + " to "
                            + notification.status()
            );
        }

        // Step 10: Process payment status.
        if (notification.status() == PaymentStatus.SUCCESSFUL) {

            activateSubscription(payment);

            payment.setStatus(PaymentStatus.SUCCESSFUL);
            payment.setCompletedAt(Instant.now());

        } else if (notification.status() == PaymentStatus.FAILED) {

            payment.setStatus(PaymentStatus.FAILED);

        } else if (notification.status() == PaymentStatus.PENDING) {

            payment.setStatus(PaymentStatus.PENDING);

        } else {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment notification status."
            );
        }

        paymentRepository.save(payment);

        // Step 11: Mark webhook as PROCESSED.
        updateWebhookStatus(
                notification,
                WebhookProcessingStatus.PROCESSED,
                Instant.now()
        );
    }

    private void updateWebhookStatus(
            VerifiedPaymentNotification notification,
            WebhookProcessingStatus status,
            Instant processedAt) {

        int updated = webhookRepository.updateEventStatus(
                notification.provider(),
                notification.providerEventId(),
                status,
                processedAt
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not update webhook event status."
            );
        }
    }

    private void activateSubscription(PaymentTransaction payment) {

        UUID subscriptionId = payment.getSubscription().getId();

        SellerSubscription subscription =
                subscriptionRepository.findByIdForUpdate(subscriptionId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Seller subscription not found."
                        ));

        if (subscription.getStatus()
                != SellerSubscriptionStatus.PENDING_PAYMENT) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Subscription cannot be activated."
            );
        }

        Instant start = Instant.now();

        Instant expiry = start.plusSeconds(
                subscription.getPlan().getDurationDays()
                        * 24L * 60L * 60L
        );

        subscription.setStatus(SellerSubscriptionStatus.ACTIVE);
        subscription.setStartedAt(start);
        subscription.setExpiresAt(expiry);

        subscriptionRepository.save(subscription);

        userService.assignRole(
                subscription.getSeller().getUser().getId(),
                "SELLER"
        );
    }
}