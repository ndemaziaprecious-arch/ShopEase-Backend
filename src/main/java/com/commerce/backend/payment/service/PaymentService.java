package com.commerce.backend.payment.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.payment.dto.PaymentRequestDto;
import com.commerce.backend.payment.dto.PaymentResponseDto;
import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;
import com.commerce.backend.seller.entity.SellerSubscription;
import com.commerce.backend.seller.entity.SellerSubscriptionStatus;
import com.commerce.backend.seller.repository.SellerSubscriptionRepository;

@Service
public class PaymentService {

    private final PaymentTransactionRepository paymentRepository;
    private final SellerSubscriptionRepository subscriptionRepository;
    private final PaymentOutboxService outboxService;

    public PaymentService(
            PaymentTransactionRepository paymentRepository,
            SellerSubscriptionRepository subscriptionRepository,
            PaymentOutboxService outboxService) {

        this.paymentRepository = paymentRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.outboxService = outboxService;
    }

    // ============================================
    // CREATE OR RESUME PAYMENT
    // ============================================

    @Transactional
    public PaymentResponseDto createPayment(
            UUID userId,
            PaymentRequestDto request,
            String idempotencyKey) {

        // 1. Validate idempotency key.

        if (idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid Idempotency-Key header is required."
            );
        }

        // 2. Validate payment method.

        if (request.paymentMethod() != PaymentMethod.MTN_MOMO) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only MTN MoMo is enabled for seller subscription payments. Orange Money is deferred."
            );
        }

        // 3. Check whether this exact idempotency key was used before.

        var existingPayment =
                paymentRepository.findByIdempotencyKey(idempotencyKey);

        if (existingPayment.isPresent()) {

            PaymentTransaction existing = existingPayment.get();

            UUID existingOwnerId = existing.getSubscription()
                    .getSeller()
                    .getUser()
                    .getId();

            if (!existingOwnerId.equals(userId)) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot access this payment."
                );
            }

            boolean sameRequest =
                    existing.getSubscription().getId()
                            .equals(request.subscriptionId())
                    && existing.getPaymentMethod()
                            == request.paymentMethod()
                    && existing.getPhoneNumber()
                            .equals(request.phoneNumber());

            if (!sameRequest) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This idempotency key was already used for a different payment request."
                );
            }

            return toDto(existing);
        }

        // 4. Find subscription.

        SellerSubscription subscription = subscriptionRepository
                .findById(request.subscriptionId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription not found."
                ));

        // 5. Verify subscription ownership.

        if (!subscription.getSeller().getUser().getId().equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot pay for another seller's subscription."
            );
        }

        // 6. Verify subscription status.

        if (subscription.getStatus()
                != SellerSubscriptionStatus.PENDING_PAYMENT) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This subscription is not awaiting payment."
            );
        }

        // 7. Check whether a payment is already processing.

        var pendingPayment = paymentRepository
                .findFirstBySubscription_IdAndStatusInOrderByCreatedAtDesc(
                        subscription.getId(),
                        List.of(
                                PaymentStatus.INITIATED,
                                PaymentStatus.PENDING
                        )
                );

        if (pendingPayment.isPresent()) {

            PaymentTransaction existing = pendingPayment.get();

            // Do not silently change the phone number while
            // the previous payment is still processing.

            if (existing.getPaymentMethod() != request.paymentMethod()
                    || !existing.getPhoneNumber()
                            .equals(request.phoneNumber())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A payment is already processing for this subscription. Please wait for it to finish before changing payment details."
                );
            }

            // Return the existing transaction.
            // Do not enqueue another payment request.

            return toDto(existing);
        }

        // 8. Validate payment amount.

        Long amount = subscription.getPlan().getPriceXaf();

        if (amount == null || amount <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid subscription payment amount."
            );
        }

        // 9. Create a new payment transaction.
        // This happens when no payment is processing,
        // including when the previous attempt has failed.

        PaymentTransaction payment = new PaymentTransaction();

        payment.setSubscription(subscription);
        payment.setPaymentMethod(request.paymentMethod());
        payment.setAmountXaf(amount);
        payment.setPhoneNumber(request.phoneNumber());
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setIdempotencyKey(idempotencyKey);

        payment.setTransactionReference(
                "SHP-" + UUID.randomUUID()
        );

        // 10. Save payment.

        PaymentTransaction savedPayment =
                paymentRepository.saveAndFlush(payment);

        // 11. Queue payment initiation.
        // Both operations participate in this transaction.

        outboxService.enqueue(savedPayment);

        // 12. Return payment details.

        return toDto(savedPayment);
    }

    // ============================================
    // GET PAYMENT STATUS
    // ============================================

    @Transactional(readOnly = true)
    public PaymentResponseDto getPaymentStatus(
            UUID userId,
            String transactionReference) {

        PaymentTransaction payment = paymentRepository
                .findByTransactionReference(transactionReference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment transaction not found."
                ));

        UUID ownerId = payment.getSubscription()
                .getSeller()
                .getUser()
                .getId();

        if (!ownerId.equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot view another user's payment."
            );
        }

        return toDto(payment);
    }

    // ============================================
    // DTO MAPPING
    // ============================================

    private PaymentResponseDto toDto(PaymentTransaction payment) {

        return new PaymentResponseDto(
                payment.getId(),
                payment.getSubscription().getId(),
                payment.getPaymentMethod(),
                payment.getAmountXaf(),
                payment.getPhoneNumber(),
                payment.getStatus(),
                payment.getTransactionReference(),
                payment.getProviderReference(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getCompletedAt()
        );
    }
}