package com.commerce.backend.cart.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.commerce.backend.cart.dto.AddCartItemRequestDto;
import com.commerce.backend.cart.dto.CartResponseDto;
import com.commerce.backend.cart.dto.UpdateCartItemRequestDto;
import com.commerce.backend.cart.service.CartService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/cart")
@PreAuthorize("hasRole('CUSTOMER')")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartResponseDto> getMyCart(
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(cartService.getMyCart(userId(jwt)));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponseDto> addItem(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AddCartItemRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cartService.addItem(userId(jwt), request));
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<CartResponseDto> updateItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID itemId,
            @Valid @RequestBody UpdateCartItemRequestDto request) {
        return ResponseEntity.ok(
                cartService.updateItem(userId(jwt), itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponseDto> removeItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID itemId) {
        return ResponseEntity.ok(
                cartService.removeItem(userId(jwt), itemId));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal Jwt jwt) {
        cartService.clearCart(userId(jwt));
        return ResponseEntity.noContent().build();
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
