package com.commerce.backend.payment.service;

import java.math.BigDecimal;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import com.commerce.backend.payment.dto.MtnParty;
import com.commerce.backend.payment.dto.MtnPaymentRequest;
import com.commerce.backend.payment.dto.MtnPaymentStatusResponse;
import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;

@Service
public class MtnMomoPaymentService {

    private final MtnMomoClient client;
    private final MtnMomoTokenService tokenService;
    private final MtnPaymentReferenceService referenceService;

    public MtnMomoPaymentService(
            MtnMomoClient client,
            MtnMomoTokenService tokenService,
            MtnPaymentReferenceService referenceService) {

        this.client = client;
        this.tokenService = tokenService;
        this.referenceService = referenceService;
    }

    public void requestPayment(PaymentTransaction payment) {

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment transaction is required."
            );
        }

        if (payment.getAmountXaf() <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero."
            );
        }

        if (payment.getPhoneNumber() == null
                || payment.getPhoneNumber().isBlank()) {

            throw new IllegalArgumentException(
                    "Customer phone number is required."
            );
        }

        if (payment.getTransactionReference() == null
                || payment.getTransactionReference().isBlank()) {

            throw new IllegalArgumentException(
                    "ShopEase transaction reference is required."
            );
        }

        String callbackUrl = client.getProperties().getCallbackUrl();

        if (callbackUrl == null || callbackUrl.isBlank()) {
            throw new IllegalStateException(
                    "MTN callback URL is not configured."
            );
        }

        // Obtain and persist a stable MTN reference.
        String requestId =
                referenceService.persistReference(payment.getId());

        payment.setProviderReference(requestId);

        String phoneNumber = payment.getPhoneNumber().trim();

        if (phoneNumber.startsWith("+")) {
            phoneNumber = phoneNumber.substring(1);
        }

        if (!phoneNumber.matches("\\d{8,15}")) {
            throw new IllegalArgumentException(
                    "Customer phone number has an invalid format."
            );
        }

        MtnParty payer = new MtnParty(
                "MSISDN",
                phoneNumber
        );

        MtnPaymentRequest request = new MtnPaymentRequest(
                BigDecimal.valueOf(payment.getAmountXaf()).toPlainString(),
                "XAF",
                payment.getTransactionReference(),
                payer,
                "ShopEase seller subscription",
                "Seller subscription payment"
        );

        String accessToken = tokenService.generateAccessToken();

        HttpHeaders headers = client.createHeaders(accessToken);

        headers.set("X-Reference-Id", requestId);
        headers.set("X-Callback-Url", callbackUrl);

        // Initiate payment with MTN.
        client.getRestClient()
                .post()
                .uri("/collection/v1_0/requesttopay")
                .headers(h -> h.addAll(headers))
                .body(request)
                .retrieve()
                .toBodilessEntity();

        payment.setProviderReference(requestId);
        payment.setStatus(PaymentStatus.PENDING);
    }

    public PaymentStatus checkPaymentStatus(
            PaymentTransaction payment) {

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment transaction is required."
            );
        }

        if (payment.getProviderReference() == null
                || payment.getProviderReference().isBlank()) {

            throw new IllegalStateException(
                    "MTN provider reference is missing."
            );
        }

        String accessToken = tokenService.generateAccessToken();

        HttpHeaders headers = client.createHeaders(accessToken);

        MtnPaymentStatusResponse response = client.getRestClient()
                .get()
                .uri(
                        "/collection/v1_0/requesttopay/{referenceId}",
                        payment.getProviderReference()
                )
                .headers(h -> h.addAll(headers))
                .retrieve()
                .body(MtnPaymentStatusResponse.class);

        if (response == null || response.status() == null) {
            throw new IllegalStateException(
                    "MTN returned an empty payment status."
            );
        }

        // Verify ShopEase transaction reference.
        if (response.externalId() == null
                || !payment.getTransactionReference()
                        .equals(response.externalId())) {

            throw new IllegalStateException(
                    "MTN transaction reference does not match."
            );
        }

        // Verify payment amount.
        BigDecimal providerAmount;

        try {
            providerAmount = new BigDecimal(response.amount());
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "MTN returned an invalid payment amount."
            );
        }

        if (providerAmount.compareTo(
                BigDecimal.valueOf(payment.getAmountXaf())) != 0) {

            throw new IllegalStateException(
                    "MTN payment amount does not match."
            );
        }

        // Verify currency.
        if (response.currency() == null
                || !"XAF".equalsIgnoreCase(response.currency())) {

            throw new IllegalStateException(
                    "MTN payment currency does not match."
            );
        }

        // Verify payer information.
        if (response.payer() == null
                || response.payer().partyId() == null
                || !"MSISDN".equalsIgnoreCase(
                        response.payer().partyIdType())) {

            throw new IllegalStateException(
                    "MTN payer information is missing or invalid."
            );
        }

        String expectedPhone = payment.getPhoneNumber().trim();

        if (expectedPhone.startsWith("+")) {
            expectedPhone = expectedPhone.substring(1);
        }

        String actualPhone = response.payer().partyId().trim();

        if (actualPhone.startsWith("+")) {
            actualPhone = actualPhone.substring(1);
        }

        if (!expectedPhone.equals(actualPhone)) {
            throw new IllegalStateException(
                    "MTN payer phone number does not match."
            );
        }

        // Convert provider status.
        return switch (response.status().toUpperCase()) {

            case "SUCCESSFUL" -> {

                if (response.financialTransactionId() == null
                        || response.financialTransactionId().isBlank()) {

                    throw new IllegalStateException(
                            "Successful MTN transaction has no financial transaction ID."
                    );
                }

                yield PaymentStatus.SUCCESSFUL;
            }

            case "FAILED" -> PaymentStatus.FAILED;

            case "PENDING" -> PaymentStatus.PENDING;

            default -> throw new IllegalStateException(
                    "Unknown MTN payment status: "
                            + response.status()
            );
        };
    }
}