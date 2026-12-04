package com.commerce.backend.product.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.commerce.backend.product.dto.ProductCategoryRequestDto;
import com.commerce.backend.product.dto.ProductCategoryResponseDto;
import com.commerce.backend.product.service.ProductCategoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
public class ProductCategoryController {

    private final ProductCategoryService categoryService;

    public ProductCategoryController(
            ProductCategoryService categoryService
    ) {
        this.categoryService = categoryService;
    }

    // ==========================================
    // PUBLIC CATEGORY ENDPOINTS
    // ==========================================

    @GetMapping("/product-categories")
    public ResponseEntity<List<ProductCategoryResponseDto>> getActiveCategories() {

        return ResponseEntity.ok(
                categoryService.getActiveCategories()
        );
    }

    @GetMapping("/product-categories/parents")
    public ResponseEntity<List<ProductCategoryResponseDto>> getParentCategories() {

        return ResponseEntity.ok(
                categoryService.getActiveParentCategories()
        );
    }

    @GetMapping("/product-categories/{parentCategoryId}/subcategories")
    public ResponseEntity<List<ProductCategoryResponseDto>> getSubcategories(
            @PathVariable UUID parentCategoryId
    ) {

        return ResponseEntity.ok(
                categoryService.getActiveSubcategories(parentCategoryId)
        );
    }

    // ==========================================
    // ADMIN CATEGORY ENDPOINTS
    // ==========================================

    @PostMapping("/admin/product-categories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductCategoryResponseDto> createCategory(
            @Valid @RequestBody ProductCategoryRequestDto request
    ) {

        ProductCategoryResponseDto response =
                categoryService.createCategory(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/admin/product-categories/{categoryId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductCategoryResponseDto> updateCategory(
            @PathVariable UUID categoryId,
            @Valid @RequestBody ProductCategoryRequestDto request
    ) {

        return ResponseEntity.ok(
                categoryService.updateCategory(categoryId, request)
        );
    }

    @GetMapping("/admin/product-categories/{categoryId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductCategoryResponseDto> getCategoryById(
            @PathVariable UUID categoryId
    ) {

        return ResponseEntity.ok(
                categoryService.getCategoryById(categoryId)
        );
    }

    @PatchMapping("/admin/product-categories/{categoryId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductCategoryResponseDto> activateCategory(
            @PathVariable UUID categoryId
    ) {

        return ResponseEntity.ok(
                categoryService.activateCategory(categoryId)
        );
    }

    @DeleteMapping("/admin/product-categories/{categoryId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateCategory(
            @PathVariable UUID categoryId
    ) {

        categoryService.deactivateCategory(categoryId);

        return ResponseEntity.noContent().build();
    }
}