package com.commerce.backend.seller.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.seller.dto.SellerSubscriptionPlanResponseDto;
import com.commerce.backend.seller.entity.SellerSubscriptionPlan;
import com.commerce.backend.seller.repository.SellerSubscriptionPlanRepository;

@Service
public class SellerSubscriptionPlanService {

    private final SellerSubscriptionPlanRepository planRepository;

    public SellerSubscriptionPlanService(
            SellerSubscriptionPlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @Transactional(readOnly = true)
    public List<SellerSubscriptionPlanResponseDto> getActivePlans() {

        return planRepository.findByActiveTrue()
                .stream()
                .map(this::toDto)
                .toList();
    }

    private SellerSubscriptionPlanResponseDto toDto(
            SellerSubscriptionPlan plan) {

        return new SellerSubscriptionPlanResponseDto(
                plan.getId(),
                plan.getName(),
                plan.getCode(),
                plan.getDescription(),
                plan.getPriceXaf(),
                plan.getProductLimit(),
                plan.getDurationDays()
        );
    }
}