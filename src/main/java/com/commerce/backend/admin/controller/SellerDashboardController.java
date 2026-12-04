package com.commerce.backend.admin.controller;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.commerce.backend.admin.dto.SellerDashboardSummaryDto;
import com.commerce.backend.admin.service.DashboardService;
@RestController @RequestMapping("/api/v1/seller/dashboard") @PreAuthorize("hasRole('SELLER')")
public class SellerDashboardController {
    private final DashboardService service;
    public SellerDashboardController(DashboardService service){this.service=service;}
    @GetMapping("/summary") public SellerDashboardSummaryDto summary(@AuthenticationPrincipal Jwt jwt){return service.sellerSummary(UUID.fromString(jwt.getSubject()));}
}
