package com.commerce.backend.seller.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.seller.dto.SellerSubscriptionRequestDto;
import com.commerce.backend.seller.dto.SellerSubscriptionResponseDto;
import com.commerce.backend.seller.service.SellerSubscriptionService;

@RestController
@RequestMapping("/api/v1/seller-subscriptions")
public class SellerSubscriptionController {

    private final SellerSubscriptionService subscriptionService;

    public SellerSubscriptionController(
            SellerSubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PostMapping
    public ResponseEntity<SellerSubscriptionResponseDto> selectPlan(
            @Valid @RequestBody SellerSubscriptionRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        SellerSubscriptionResponseDto response =
                subscriptionService.selectPlan(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<SellerSubscriptionResponseDto>> getHistory(
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                subscriptionService.getSubscriptionHistory(userId)
        );
    }

    @GetMapping("/current")
    public ResponseEntity<SellerSubscriptionResponseDto> getCurrent(
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                subscriptionService.getCurrentSubscription(userId)
        );
    }
}