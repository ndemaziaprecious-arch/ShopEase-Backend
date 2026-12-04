package com.commerce.backend.product.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.product.dto.ProductCreateRequestDto;
import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.dto.ProductUpdateRequestDto;
import com.commerce.backend.product.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Retrieves all ShopEase-owned products,
     * including DRAFT, ACTIVE and ARCHIVED products.
     */
    @GetMapping
    public ResponseEntity<Page<ProductResponseDto>> getShopEaseProducts(
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return ResponseEntity.ok(
                productService.getShopEaseProducts(pageable)
        );
    }

    /**
     * Creates a product owned by ShopEase.
     */
    @PostMapping
    public ResponseEntity<ProductResponseDto> createProduct(
            @Valid @RequestBody ProductCreateRequestDto request) {

        ProductResponseDto response =
                productService.createShopEaseProduct(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Updates a ShopEase-owned product.
     */
    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponseDto> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductUpdateRequestDto request) {

        ProductResponseDto response =
                productService.updateShopEaseProduct(productId, request);

        return ResponseEntity.ok(response);
    }

    /**
     * Activates a ShopEase-owned product.
     */
    @PatchMapping("/{productId}/activate")
    public ResponseEntity<ProductResponseDto> activateProduct(
            @PathVariable UUID productId) {

        ProductResponseDto response =
                productService.activateShopEaseProduct(productId);

        return ResponseEntity.ok(response);
    }

    /**
     * Archives a ShopEase-owned product.
     */
    @PatchMapping("/{productId}/archive")
    public ResponseEntity<ProductResponseDto> archiveProduct(
            @PathVariable UUID productId) {

        ProductResponseDto response =
                productService.archiveShopEaseProduct(productId);

        return ResponseEntity.ok(response);
    }
}