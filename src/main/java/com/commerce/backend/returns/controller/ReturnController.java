package com.commerce.backend.returns.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.returns.dto.*;
import com.commerce.backend.returns.service.ReturnService;
import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1")
public class ReturnController {
    private final ReturnService service;
    public ReturnController(ReturnService service){this.service=service;}
    @PostMapping("/orders/{orderId}/returns") @PreAuthorize("hasRole('CUSTOMER')") @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponseDto create(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID orderId,@Valid @RequestBody ReturnRequestCreateDto request){return service.create(UUID.fromString(jwt.getSubject()),orderId,request);}
    @GetMapping("/returns") @PreAuthorize("hasRole('CUSTOMER')")
    public List<ReturnResponseDto> mine(@AuthenticationPrincipal Jwt jwt){return service.customerList(UUID.fromString(jwt.getSubject()));}
    @GetMapping("/admin/returns") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public List<ReturnResponseDto> adminList(){return service.adminList();}
    @PatchMapping("/admin/returns/{id}/review") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ReturnResponseDto review(@PathVariable UUID id,@Valid @RequestBody ReturnReviewRequestDto request){return service.review(id,request);}
    @PatchMapping("/admin/returns/{id}/complete-refund") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ReturnResponseDto complete(@PathVariable UUID id,@Valid @RequestBody RefundCompletionRequestDto request){return service.completeManualRefund(id,request);}
}
