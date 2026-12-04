package com.commerce.backend.payment.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.commerce.backend.payment.event.PaymentInitiationEvent;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Component
public class PaymentInitiationListener {

    private final PaymentTransactionRepository paymentRepository;
    private final PaymentGatewayFactory gatewayFactory;
    private final PaymentInitiationUpdateService updateService;

    public PaymentInitiationListener(
            PaymentTransactionRepository paymentRepository,
            PaymentGatewayFactory gatewayFactory,
            PaymentInitiationUpdateService updateService) {

        this.paymentRepository = paymentRepository;
        this.gatewayFactory = gatewayFactory;
        this.updateService = updateService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePaymentInitiation(PaymentInitiationEvent event) {

        try {
            var payment = paymentRepository.findById(event.paymentId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Payment transaction not found."
                    ));

            var gateway = gatewayFactory.getGateway(
                    payment.getPaymentMethod()
            );

            var result = gateway.initiatePayment(payment);

            updateService.markPending(
                    payment.getId(),
                    result.providerReference()
            );

        } catch (Exception exception) {

            updateService.markUncertain(event.paymentId());
        }
    }
}