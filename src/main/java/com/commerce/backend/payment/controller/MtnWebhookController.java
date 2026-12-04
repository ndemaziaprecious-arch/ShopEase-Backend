package com.commerce.backend.payment.controller;

import com.commerce.backend.payment.dto.MtnPaymentCallbackRequest;
import com.commerce.backend.payment.security.MtnWebhookIpValidator;
import com.commerce.backend.payment.service.MtnWebhookEventService;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks/mtn")
public class MtnWebhookController {

    private static final Logger log =
            LoggerFactory.getLogger(MtnWebhookController.class);

    private static final int MAX_EXTERNAL_ID_LENGTH = 150;

    private final MtnWebhookEventService eventService;
    private final MtnWebhookIpValidator ipValidator;

    public MtnWebhookController(
            MtnWebhookEventService eventService,
            MtnWebhookIpValidator ipValidator) {

        this.eventService = eventService;
        this.ipValidator = ipValidator;
    }

    @PostMapping
    public ResponseEntity<Void> receiveCallback(
            @RequestBody(required = false)
            MtnPaymentCallbackRequest callback,
            HttpServletRequest request) {

        // 1. Verify callback source IP.
        if (!ipValidator.isAllowed(request.getRemoteAddr())) {
            log.warn(
                    "Rejected MTN webhook from unauthorized IP: {}",
                    request.getRemoteAddr()
            );

            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // 2. Validate callback information.
        if (callback == null
                || callback.externalId() == null
                || callback.externalId().isBlank()
                || callback.externalId().length() > MAX_EXTERNAL_ID_LENGTH) {

            return ResponseEntity.badRequest().build();
        }

        // 3. Register the callback.
        try {

            eventService.registerCallback(callback.externalId());

            return ResponseEntity.accepted().build();

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest().build();

        } catch (Exception exception) {

            log.error(
                    "Failed to register MTN webhook callback.",
                    exception
            );

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }
}