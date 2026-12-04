package com.commerce.backend.product.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.commerce.backend.product.dto.ProductImageResponseDto;
import com.commerce.backend.product.entity.ProductImage;
import com.commerce.backend.product.service.ProductImageService;

import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/v1")
public class ProductImageController {

    private final ProductImageService productImageService;

    public ProductImageController(ProductImageService productImageService) {
        this.productImageService = productImageService;
    }

    @PostMapping(
            value = "/seller/products/{productId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductImageResponseDto> uploadSellerProductImage(
            @PathVariable UUID productId,
            @RequestPart("file") @NotNull MultipartFile file) {

        ProductImage image =
                productImageService.uploadSellerProductImage(productId, file);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(image));
    }

    @PostMapping(
            value = "/admin/products/{productId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductImageResponseDto> uploadShopEaseProductImage(
            @PathVariable UUID productId,
            @RequestPart("file") @NotNull MultipartFile file) {

        ProductImage image =
                productImageService.uploadShopEaseProductImage(productId, file);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(image));
    }

    /**
     * Admin image retrieval.
     * Allows images to be retrieved even when the product is a DRAFT.
     */
    @GetMapping("/admin/products/{productId}/images")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ProductImageResponseDto>> getAdminProductImages(
            @PathVariable UUID productId) {

        return ResponseEntity.ok(
                productImageService.getShopEaseProductImages(productId)
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    /**
     * Public image retrieval.
     */
    @GetMapping("/products/{productId}/images")
    public ResponseEntity<List<ProductImageResponseDto>> getPublicProductImages(
            @PathVariable UUID productId) {

        return ResponseEntity.ok(
                productImageService.getPublicProductImages(productId)
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    private ProductImageResponseDto toResponse(ProductImage image) {

        return new ProductImageResponseDto(
                image.getId(),
                image.getImageUrl(),
                image.getDisplayOrder(),
                image.isPrimary(),
                image.getCreatedAt()
        );
    }
}