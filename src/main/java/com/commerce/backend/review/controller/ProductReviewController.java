package com.commerce.backend.review.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.review.dto.*;
import com.commerce.backend.review.service.ProductReviewService;
import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1")
public class ProductReviewController {
    private final ProductReviewService service;
    public ProductReviewController(ProductReviewService service){this.service=service;}
    @GetMapping("/products/{productId}/reviews")
    public List<ReviewResponseDto> publicReviews(@PathVariable UUID productId){return service.publicReviews(productId);}
    @PostMapping("/products/{productId}/reviews") @PreAuthorize("hasRole('CUSTOMER')") @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponseDto create(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID productId,@RequestParam UUID orderId,@Valid @RequestBody ReviewCreateRequestDto request){return service.create(UUID.fromString(jwt.getSubject()),productId,orderId,request);}
    @GetMapping("/admin/reviews/pending") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public List<ReviewResponseDto> pending(){return service.pending();}
    @PatchMapping("/admin/reviews/{id}") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ReviewResponseDto moderate(@PathVariable UUID id,@Valid @RequestBody ReviewModerationRequestDto request){return service.moderate(id,request);}
}
