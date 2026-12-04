package com.commerce.backend.inventory.controller;

import java.util.UUID;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.inventory.dto.InventoryResponseDto;
import com.commerce.backend.inventory.dto.InventoryUpdateRequestDto;
import com.commerce.backend.inventory.service.InventoryService;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.seller.service.SellerSubscriptionAccessService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class InventoryController {
    private final InventoryService inventoryService; private final ProductRepository productRepository;
    private final SellerSubscriptionAccessService accessService;
    public InventoryController(InventoryService inventoryService, ProductRepository productRepository, SellerSubscriptionAccessService accessService) {
        this.inventoryService=inventoryService; this.productRepository=productRepository; this.accessService=accessService;
    }
    @GetMapping("/seller/inventory") @PreAuthorize("hasRole('SELLER')")
    public List<InventoryResponseDto> sellerList(@AuthenticationPrincipal Jwt jwt) {
        UUID uid=UUID.fromString(jwt.getSubject()); var subscription=accessService.verifySellerAccess(uid);
        return inventoryService.getSellerInventory(subscription.getSeller().getId());
    }
    @GetMapping("/seller/inventory/{productId}") @PreAuthorize("hasRole('SELLER')")
    public InventoryResponseDto sellerGet(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID productId) {
        UUID uid=UUID.fromString(jwt.getSubject()); var subscription=accessService.verifySellerAccess(uid);
        var product=productRepository.findById(productId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found."));
        if(!java.util.Objects.equals(product.getSellerId(), subscription.getSeller().getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You do not own this product.");
        return inventoryService.get(productId);
    }
    @PutMapping("/seller/inventory/{productId}") @PreAuthorize("hasRole('SELLER')")
    public InventoryResponseDto sellerUpdate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID productId, @Valid @RequestBody InventoryUpdateRequestDto request) {
        UUID uid=UUID.fromString(jwt.getSubject()); var subscription=accessService.verifySellerAccess(uid);
        var product=productRepository.findById(productId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found."));
        if(!java.util.Objects.equals(product.getSellerId(), subscription.getSeller().getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You do not own this product.");
        return inventoryService.update(productId,request);
    }
    @GetMapping("/admin/inventory/low-stock") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public List<InventoryResponseDto> lowStock(){return inventoryService.getLowStock();}
    @GetMapping("/admin/inventory/{productId}") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public InventoryResponseDto adminGet(@PathVariable UUID productId){return inventoryService.get(productId);}
    @PutMapping("/admin/inventory/{productId}") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public InventoryResponseDto adminUpdate(@PathVariable UUID productId,@Valid @RequestBody InventoryUpdateRequestDto request){return inventoryService.update(productId,request);}
}
