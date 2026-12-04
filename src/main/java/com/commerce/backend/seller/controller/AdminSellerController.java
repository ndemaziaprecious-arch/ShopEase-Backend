package com.commerce.backend.seller.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.security.annotation.AdminOnly;
import com.commerce.backend.seller.dto.SellerResponseDto;
import com.commerce.backend.seller.dto.SellerReviewRequestDto;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.service.SellerService;

@RestController
@RequestMapping("/api/v1/admin/sellers")
@AdminOnly
public class AdminSellerController {

    private final SellerService sellerService;

    public AdminSellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    // View all seller applications
    @GetMapping("/applications")
    public ResponseEntity<List<SellerResponseDto>> getAllApplications() {

        return ResponseEntity.ok(
                sellerService.getAllApplications()
        );
    }

    // View applications by status
    @GetMapping("/applications/status")
    public ResponseEntity<List<SellerResponseDto>> getApplicationsByStatus(
            @RequestParam SellerStatus status) {

        return ResponseEntity.ok(
                sellerService.getApplicationsByStatus(status)
        );
    }

    // Approve or reject an application
    @PatchMapping("/applications/{sellerId}/review")
    public ResponseEntity<SellerResponseDto> reviewApplication(
            @PathVariable UUID sellerId,
            @Valid @RequestBody SellerReviewRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID adminId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                sellerService.reviewApplication(
                        sellerId,
                        adminId,
                        request
                )
        );
    }
}