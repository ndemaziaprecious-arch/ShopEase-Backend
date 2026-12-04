package com.commerce.backend.order.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.order.dto.OrderResponseDto;
import com.commerce.backend.order.dto.SellerFulfillmentUpdateDto;
import com.commerce.backend.order.service.OrderService;
import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1/seller/orders") @PreAuthorize("hasRole('SELLER')")
public class SellerOrderController {
    private final OrderService orderService;
    public SellerOrderController(OrderService orderService){this.orderService=orderService;}
    @GetMapping public List<OrderResponseDto> list(@AuthenticationPrincipal Jwt jwt){return orderService.sellerOrders(UUID.fromString(jwt.getSubject()));}
    @PatchMapping("/{orderId}/fulfillment") public OrderResponseDto update(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId,@Valid @RequestBody SellerFulfillmentUpdateDto request){return orderService.updateSellerFulfillment(UUID.fromString(jwt.getSubject()),orderId,request.status());}
}
