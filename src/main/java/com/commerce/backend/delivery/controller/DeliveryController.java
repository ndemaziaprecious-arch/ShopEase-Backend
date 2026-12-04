package com.commerce.backend.delivery.controller;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.delivery.dto.*;
import com.commerce.backend.delivery.service.DeliveryService;
import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1")
public class DeliveryController {
    private final DeliveryService service;
    public DeliveryController(DeliveryService service){this.service=service;}
    @GetMapping("/orders/{orderId}/delivery") @PreAuthorize("hasRole('CUSTOMER')")
    public DeliveryResponseDto customer(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId){return service.customerTracking(UUID.fromString(jwt.getSubject()),orderId);}
    @PostMapping("/admin/deliveries/{orderId}") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')") @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponseDto create(@PathVariable UUID orderId,@RequestParam(required=false) String carrier,@RequestParam(required=false) String note){return service.create(orderId,carrier,note);}
    @PatchMapping("/admin/deliveries/{orderId}") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public DeliveryResponseDto update(@PathVariable UUID orderId,@Valid @RequestBody DeliveryUpdateRequestDto request,@AuthenticationPrincipal Jwt jwt){return service.update(orderId,request,UUID.fromString(jwt.getSubject()));}
    @GetMapping("/admin/deliveries/{orderId}") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public DeliveryResponseDto admin(@PathVariable UUID orderId){return service.adminTracking(orderId);}
}
