package com.commerce.backend.product.controller;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.dto.ProductSearchRequestDto;
import com.commerce.backend.product.service.ProductSearchService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductSearchService productSearchService;

    public ProductController(ProductSearchService productSearchService) {
        this.productSearchService = productSearchService;
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponseDto>> searchProducts(
            @Valid @ModelAttribute ProductSearchRequestDto request) {

        Page<ProductResponseDto> products =
                productSearchService.searchProducts(request);

        return ResponseEntity.ok(products);
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponseDto> getProduct(
            @PathVariable UUID productId) {

        ProductResponseDto product =
                productSearchService.getActiveProductById(productId);

        return ResponseEntity.ok(product);
    }
}