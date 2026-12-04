package com.commerce.backend.seller.controller;

import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.security.annotation.CustomerOnly;
import com.commerce.backend.seller.dto.SellerApplicationRequestDto;
import com.commerce.backend.seller.dto.SellerResponseDto;
import com.commerce.backend.seller.service.SellerService;

@RestController
@RequestMapping("/api/v1/sellers")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    // CUSTOMER: Submit seller application
    @PostMapping("/applications")
    @CustomerOnly
    public ResponseEntity<SellerResponseDto> applyToBecomeSeller(
            @Valid @RequestBody SellerApplicationRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        SellerResponseDto response =
                sellerService.applyToBecomeSeller(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // CUSTOMER / SELLER: Get the logged-in user's application
    @GetMapping("/applications/me")
    public ResponseEntity<SellerResponseDto> getMyApplication(
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        SellerResponseDto response =
                sellerService.getMyApplication(userId);

        return ResponseEntity.ok(response);
    }
}