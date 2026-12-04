package com.commerce.backend.order.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.order.dto.OrderPaymentRequestDto;
import com.commerce.backend.order.dto.OrderPaymentResponseDto;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.order.entity.OrderPayment;
import com.commerce.backend.order.entity.OrderPaymentMethod;
import com.commerce.backend.order.entity.OrderPaymentStatus;
import com.commerce.backend.order.entity.OrderStatus;
import com.commerce.backend.order.repository.OrderPaymentRepository;
import com.commerce.backend.payment.dto.MtnParty;
import com.commerce.backend.payment.dto.MtnPaymentRequest;
import com.commerce.backend.payment.dto.MtnPaymentStatusResponse;
import com.commerce.backend.payment.service.MtnMomoClient;
import com.commerce.backend.payment.service.MtnMomoTokenService;

@Service
public class OrderPaymentService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderPaymentService.class);

    private static final int BODY_PREVIEW_MAX_LENGTH = 240;

    private final OrderPaymentRepository paymentRepository;
    private final OrderService orderService;
    private final MtnMomoClient mtnClient;
    private final MtnMomoTokenService tokenService;

    public OrderPaymentService(
            OrderPaymentRepository paymentRepository,
            OrderService orderService,
            MtnMomoClient mtnClient,
            MtnMomoTokenService tokenService) {

        this.paymentRepository = paymentRepository;
        this.orderService = orderService;
        this.mtnClient = mtnClient;
        this.tokenService = tokenService;
    }

    // =========================================================
    // INITIATE MTN MOMO PAYMENT
    // =========================================================

    @Transactional
    public OrderPaymentResponseDto initiate(
            UUID customerId,
            UUID orderId,
            OrderPaymentRequestDto request,
            String idempotencyKey) {

        if (idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid Idempotency-Key header is required."
            );
        }

        // IDEMPOTENCY PROTECTION
        var duplicate = paymentRepository.findByIdempotencyKey(idempotencyKey);

        if (duplicate.isPresent()) {
            OrderPayment existing = duplicate.get();

            if (!existing.getOrder().getCustomer().getId().equals(customerId)
                    || !existing.getOrder().getId().equals(orderId)
                    || !existing.getPhoneNumber().equals(request.phoneNumber())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This idempotency key has already been used for a different payment."
                );
            }

            return toDto(existing);
        }

        // FIND AND VALIDATE ORDER
        CustomerOrder order = orderService.findOrderForPayment(customerId, orderId);

        if (order.getPaymentMethod() != OrderPaymentMethod.MTN_MOMO
                || order.getStatus() != OrderStatus.PENDING_PAYMENT) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This order is not awaiting an MTN MoMo payment."
            );
        }

        // PREVENT DUPLICATE PAYMENT RECORDS
        if (paymentRepository.findByOrder_Id(orderId).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A payment has already been initiated for this order."
            );
        }

        // CREATE PAYMENT RECORD
        OrderPayment payment = new OrderPayment();
        payment.setOrder(order);
        payment.setAmountXaf(order.getTotalXaf());
        payment.setPhoneNumber(request.phoneNumber().trim());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setTransactionReference("SHP-ORDER-" + UUID.randomUUID());
        payment.setProviderReference(mtnClient.generateRequestId());

        payment = paymentRepository.saveAndFlush(payment);

        // SUBMIT PAYMENT TO MTN
        try {
            log.info(
                    "Starting MTN payment initiation. Order ID: {}, Payment ID: {}",
                    orderId,
                    payment.getId()
            );

            mtnClient.requireConfigured();

            String phone = normalizePhone(payment.getPhoneNumber());
            String mtnCurrency = resolveMtnCurrency();

            MtnPaymentRequest mtnRequest = new MtnPaymentRequest(
                    payment.getAmountXaf().toBigIntegerExact().toString(),
                    mtnCurrency,
                    payment.getTransactionReference(),
                    new MtnParty("MSISDN", phone),
                    "ShopEase order payment",
                    "Order " + order.getOrderNumber()
            );

            log.info("Requesting MTN authentication token. Order ID: {}", orderId);

            String accessToken = tokenService.generateAccessToken();

            log.info("MTN authentication token obtained. Order ID: {}", orderId);

            HttpHeaders headers = mtnClient.createHeaders(accessToken);
            headers.set("X-Reference-Id", payment.getProviderReference());

            log.info("Submitting payment request to MTN. Order ID: {}", orderId);

            mtnClient.getRestClient()
                    .post()
                    .uri("/collection/v1_0/requesttopay")
                    .headers(h -> h.addAll(headers))
                    .body(mtnRequest)
                    .retrieve()
                    .toBodilessEntity();

            payment.setStatus(OrderPaymentStatus.PENDING);
            payment.setFailureReason(null);

            log.info(
                    "MTN accepted payment request. Awaiting customer approval. Order ID: {}",
                    orderId
            );

            return toDto(payment);

        } catch (RestClientResponseException ex) {
            int statusCode = ex.getStatusCode().value();

            log.error(
                    "MTN rejected payment initiation. Order ID: {}, HTTP status: {}, Body: {}",
                    orderId,
                    statusCode,
                    bodyPreview(ex.getResponseBodyAsString())
            );

            if (ex.getStatusCode().is4xxClientError()
                    && statusCode != 408
                    && statusCode != 429) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "MTN rejected the payment request. HTTP " + statusCode
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    temporaryPaymentError()
            );

        } catch (IllegalStateException ex) {
            log.error(
                    "MTN authentication or configuration failure. Order ID: {}. Reason: {}",
                    orderId,
                    ex.getMessage()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    temporaryPaymentError()
            );

        } catch (Exception ex) {
            log.error(
                    "Unexpected MTN payment initiation error. Order ID: {}, Error type: {}",
                    orderId,
                    ex.getClass().getSimpleName(),
                    ex
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    temporaryPaymentError()
            );
        }
    }

    // =========================================================
    // REFRESH MTN PAYMENT STATUS
    // =========================================================

    @Transactional
    public OrderPaymentResponseDto refreshStatus(
            UUID customerId,
            UUID orderId) {

        CustomerOrder order = orderService.findOrderForPayment(customerId, orderId);

        OrderPayment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No payment has been initiated for this order."
                ));

        if (!payment.getOrder().getCustomer().getId().equals(customerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot view this payment."
            );
        }

        if (payment.getStatus() == OrderPaymentStatus.SUCCESSFUL
                || payment.getStatus() == OrderPaymentStatus.FAILED
                || payment.getStatus() == OrderPaymentStatus.CANCELLED) {

            return toDto(payment);
        }

        try {
            log.info("Refreshing MTN payment status. Order ID: {}", orderId);

            String accessToken = tokenService.generateAccessToken();

            HttpHeaders headers = mtnClient.createHeaders(accessToken);

            MtnPaymentStatusResponse status = mtnClient
                    .getRestClient()
                    .get()
                    .uri(
                            "/collection/v1_0/requesttopay/{referenceId}",
                            payment.getProviderReference()
                    )
                    .headers(h -> h.addAll(headers))
                    .retrieve()
                    .body(MtnPaymentStatusResponse.class);

            verifyProviderResponse(payment, status);

            String providerStatus = status.status().toUpperCase();

            if ("SUCCESSFUL".equals(providerStatus)) {
                payment.setStatus(OrderPaymentStatus.SUCCESSFUL);
                payment.setCompletedAt(Instant.now());
                payment.setFailureReason(null);

                orderService.markPaid(order, customerId);

                log.info("MTN payment successfully confirmed. Order ID: {}", orderId);

            } else if ("FAILED".equals(providerStatus)) {
                payment.setStatus(OrderPaymentStatus.FAILED);
                payment.setFailureReason("MTN reported payment failure.");

                orderService.markPaymentFailed(
                        order,
                        payment.getFailureReason(),
                        customerId
                );

                log.warn("MTN reported payment failure. Order ID: {}", orderId);

            } else if ("PENDING".equals(providerStatus)) {
                payment.setStatus(OrderPaymentStatus.PENDING);

                log.info("MTN payment is still pending. Order ID: {}", orderId);

            } else {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "MTN returned an unsupported payment status."
                );
            }

        } catch (RestClientResponseException ex) {
            log.error(
                    "MTN payment status request failed. Order ID: {}, HTTP status: {}, Body: {}",
                    orderId,
                    ex.getStatusCode().value(),
                    bodyPreview(ex.getResponseBodyAsString())
            );

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not retrieve payment status from MTN. HTTP "
                            + ex.getStatusCode().value()
            );

        } catch (IllegalStateException ex) {
            log.error(
                    "MTN authentication or configuration failure during status refresh. Order ID: {}. Reason: {}",
                    orderId,
                    ex.getMessage()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    temporaryPaymentError()
            );
        }

        return toDto(payment);
    }

    // =========================================================
    // VERIFY MTN PAYMENT RESPONSE
    // =========================================================

    private void verifyProviderResponse(
            OrderPayment payment,
            MtnPaymentStatusResponse response) {

        if (response == null
                || response.status() == null
                || response.externalId() == null
                || !response.externalId().equals(payment.getTransactionReference())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "MTN payment reference verification failed."
            );
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(response.amount());
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "MTN returned an invalid payment amount."
            );
        }

        String expectedCurrency = resolveMtnCurrency();

        if (amount.compareTo(payment.getAmountXaf()) != 0
                || !expectedCurrency.equalsIgnoreCase(response.currency())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "MTN payment amount or currency did not match the order."
            );
        }

        if (response.payer() == null
                || response.payer().partyId() == null
                || !"MSISDN".equalsIgnoreCase(response.payer().partyIdType())
                || !normalizePhone(response.payer().partyId())
                        .equals(normalizePhone(payment.getPhoneNumber()))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "MTN payer verification failed."
            );
        }
    }

    // =========================================================
    // CURRENCY RESOLUTION
    // =========================================================

    private String resolveMtnCurrency() {
        String env = mtnClient.getProperties().getTargetEnvironment();
        if (env != null && "sandbox".equalsIgnoreCase(env.trim())) {
            return "EUR";
        }
        return "XAF";
    }

    // =========================================================
    // PHONE NUMBER NORMALIZATION
    // =========================================================

    private String normalizePhone(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("[^0-9]", "");
    }

    // =========================================================
    // LOG BODY PREVIEW
    // =========================================================

    private static String bodyPreview(String body) {
        if (body == null || body.isBlank()) {
            return "<empty>";
        }

        String singleLine = body.replaceAll("\\s+", " ").trim();

        if (singleLine.length() <= BODY_PREVIEW_MAX_LENGTH) {
            return singleLine;
        }

        return singleLine.substring(0, BODY_PREVIEW_MAX_LENGTH) + "...";
    }

    // =========================================================
    // CUSTOMER-FRIENDLY ERROR MESSAGE
    // =========================================================

    private String temporaryPaymentError() {
        return "MTN payment service is temporarily unavailable. "
                + "Your order is still awaiting payment. "
                + "Please try again later.";
    }

    // =========================================================
    // PAYMENT RESPONSE DTO
    // =========================================================

    private OrderPaymentResponseDto toDto(OrderPayment payment) {
        return new OrderPaymentResponseDto(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getTransactionReference(),
                payment.getAmountXaf(),
                payment.getPhoneNumber(),
                payment.getStatus(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getCompletedAt()
        );
    }
}