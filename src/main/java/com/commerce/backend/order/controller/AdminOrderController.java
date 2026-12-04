package com.commerce.backend.order.controller;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.order.dto.AdminOrderStatusRequestDto;
import com.commerce.backend.order.dto.OrderResponseDto;
import com.commerce.backend.order.service.OrderService;
import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/admin/orders") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
public class AdminOrderController {
    private final OrderService orderService;
    public AdminOrderController(OrderService orderService){this.orderService=orderService;}
    @GetMapping public List<OrderResponseDto> list(){return orderService.adminOrders();}
    @PatchMapping("/{orderId}/status") public OrderResponseDto update(@PathVariable UUID orderId,@Valid @RequestBody AdminOrderStatusRequestDto request,@AuthenticationPrincipal Jwt jwt){return orderService.adminSetStatus(orderId,request.status(),request.note(),UUID.fromString(jwt.getSubject()));}
}
