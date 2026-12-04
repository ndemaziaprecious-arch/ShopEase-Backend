package com.commerce.backend.order.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.order.dto.*;
import com.commerce.backend.order.service.OrderPaymentService;
import com.commerce.backend.order.service.OrderService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/orders")
@PreAuthorize("hasRole('CUSTOMER')")
public class OrderController {
    private final OrderService orderService; private final OrderPaymentService paymentService;
    public OrderController(OrderService orderService, OrderPaymentService paymentService) { this.orderService=orderService; this.paymentService=paymentService; }
    @PostMapping("/checkout") @ResponseStatus(HttpStatus.CREATED)
    public OrderResponseDto checkout(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CheckoutRequestDto request) { return orderService.checkout(userId(jwt),request); }
    @GetMapping public List<OrderResponseDto> list(@AuthenticationPrincipal Jwt jwt) { return orderService.customerOrders(userId(jwt)); }
    @GetMapping("/{orderId}") public OrderResponseDto get(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId){return orderService.getCustomerOrder(userId(jwt),orderId);}
    @GetMapping("/{orderId}/history") public List<OrderHistoryResponseDto> history(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId){return orderService.history(userId(jwt),orderId);}
    @PostMapping("/{orderId}/cancel") public OrderResponseDto cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId){return orderService.cancel(userId(jwt),orderId);}
    @PostMapping("/{orderId}/payment") public OrderPaymentResponseDto pay(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody OrderPaymentRequestDto request){return paymentService.initiate(userId(jwt),orderId,request,key);}
    @GetMapping("/{orderId}/payment") public OrderPaymentResponseDto paymentStatus(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId){return paymentService.refreshStatus(userId(jwt),orderId);}
    private UUID userId(Jwt jwt){return UUID.fromString(jwt.getSubject());}
}
