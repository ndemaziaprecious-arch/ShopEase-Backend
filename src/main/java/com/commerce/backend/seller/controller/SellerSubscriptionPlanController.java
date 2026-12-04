package com.commerce.backend.seller.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.seller.dto.SellerSubscriptionPlanResponseDto;
import com.commerce.backend.seller.service.SellerSubscriptionPlanService;

@RestController
@RequestMapping("/api/v1/seller-subscription-plans")
public class SellerSubscriptionPlanController {

    private final SellerSubscriptionPlanService planService;

    public SellerSubscriptionPlanController(
            SellerSubscriptionPlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public ResponseEntity<List<SellerSubscriptionPlanResponseDto>> getActivePlans() {

        return ResponseEntity.ok(
                planService.getActivePlans()
        );
    }
}