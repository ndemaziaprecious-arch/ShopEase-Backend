package com.commerce.backend.product.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.product.dto.ProductRejectionRequestDto;
import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.service.SellerProductReviewService;
import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/v1/admin/seller-products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSellerProductReviewController {

    private final SellerProductReviewService reviewService;

    public AdminSellerProductReviewController(
            SellerProductReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/pending")
    public ResponseEntity<Page<ProductResponseDto>> getPendingProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        if (page < 0 || size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Invalid pagination parameters."
            );
        }

        return ResponseEntity.ok(
                reviewService.getPendingProducts(
                        PageRequest.of(
                                page,
                                size,
                                Sort.by(Sort.Direction.ASC, "createdAt")
                        )
                )
        );
    }

    @PatchMapping("/{productId}/approve")
    public ResponseEntity<ProductResponseDto> approveProduct(
            @PathVariable UUID productId) {

        return ResponseEntity.ok(
                reviewService.approveProduct(productId)
        );
    }

    @PatchMapping("/{productId}/reject")
public ResponseEntity<ProductResponseDto> rejectProduct(
        @PathVariable UUID productId,
        @Valid @RequestBody ProductRejectionRequestDto request) {

    return ResponseEntity.ok(
            reviewService.rejectProduct(
                    productId,
                    request.reason()
            )
    );
}
}