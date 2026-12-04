package com.commerce.backend.seller.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.seller.entity.SellerSubscriptionPlan;

@Repository
public interface SellerSubscriptionPlanRepository
        extends JpaRepository<SellerSubscriptionPlan, UUID> {

    Optional<SellerSubscriptionPlan> findByCode(String code);

    List<SellerSubscriptionPlan> findByActiveTrue();

    boolean existsByCode(String code);
}