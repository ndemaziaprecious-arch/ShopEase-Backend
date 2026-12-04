package com.commerce.backend.product.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.dto.ProductCreateRequestDto;
import com.commerce.backend.product.dto.ProductUpdateRequestDto;
import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.service.SellerProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/seller/products")
@PreAuthorize("hasRole('SELLER')")
public class SellerProductController {

    private final SellerProductService sellerProductService;

    public SellerProductController(
            SellerProductService sellerProductService) {
        this.sellerProductService = sellerProductService;
    }

    @PostMapping
    public ResponseEntity<ProductResponseDto> createProduct(
            @Valid @RequestBody ProductCreateRequestDto request) {

        ProductResponseDto response =
                sellerProductService.createProduct(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponseDto> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductUpdateRequestDto request) {

        return ResponseEntity.ok(
                sellerProductService.updateProduct(productId, request)
        );
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponseDto> getProduct(
            @PathVariable UUID productId) {

        return ResponseEntity.ok(
                sellerProductService.getProduct(productId)
        );
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponseDto>> getMyProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                sellerProductService.getMyProducts(page, size)
        );
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<ProductResponseDto>> getMyProductsByStatus(
            @PathVariable ProductStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                sellerProductService.getMyProductsByStatus(
                        status, page, size
                )
        );
    }

    @PatchMapping("/{productId}/archive")
    public ResponseEntity<Void> archiveProduct(
            @PathVariable UUID productId) {

        sellerProductService.archiveProduct(productId);

        return ResponseEntity.noContent().build();
    }
}