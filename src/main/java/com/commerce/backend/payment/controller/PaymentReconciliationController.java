package com.commerce.backend.payment.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.service.PaymentReconciliationService;
import com.commerce.backend.security.annotation.AdminOnly;

@RestController
@RequestMapping("/api/v1/admin/payments")
@AdminOnly
public class PaymentReconciliationController {

    private final PaymentReconciliationService reconciliationService;

    public PaymentReconciliationController(
            PaymentReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping("/{paymentId}/reconcile")
    public ResponseEntity<PaymentStatus> reconcilePayment(
            @PathVariable UUID paymentId) {

        PaymentStatus status =
                reconciliationService.reconcilePayment(paymentId);

        return ResponseEntity.ok(status);
    }
}