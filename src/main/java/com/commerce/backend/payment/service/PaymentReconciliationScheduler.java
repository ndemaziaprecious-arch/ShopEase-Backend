package com.commerce.backend.payment.service;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Component
public class PaymentReconciliationScheduler {

    private final PaymentTransactionRepository paymentRepository;
    private final PaymentReconciliationService reconciliationService;

    public PaymentReconciliationScheduler(
            PaymentTransactionRepository paymentRepository,
            PaymentReconciliationService reconciliationService) {

        this.paymentRepository = paymentRepository;
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(fixedDelayString = "${payment.reconciliation.interval:60000}")
    public void reconcilePendingPayments() {

        List<PaymentTransaction> pendingPayments =
                paymentRepository.findByStatusInOrderByCreatedAtAsc(
                        List.of(
                                PaymentStatus.INITIATED,
                                PaymentStatus.PENDING
                        )
                );

        for (PaymentTransaction payment : pendingPayments) {

            try {
                reconciliationService.reconcilePayment(payment.getId());

            } catch (Exception exception) {

                // One failed reconciliation must not stop the others.
                System.err.println(
                        "Could not reconcile payment "
                                + payment.getId()
                                + ": "
                                + exception.getMessage()
                );
            }
        }
    }
}