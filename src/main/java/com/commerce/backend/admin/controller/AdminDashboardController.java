package com.commerce.backend.admin.controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.commerce.backend.admin.dto.AdminDashboardSummaryDto;
import com.commerce.backend.admin.service.DashboardService;
@RestController @RequestMapping("/api/v1/admin/dashboard") @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
public class AdminDashboardController {
    private final DashboardService service;
    public AdminDashboardController(DashboardService service){this.service=service;}
    @GetMapping("/summary") public AdminDashboardSummaryDto summary(){return service.adminSummary();}
}
