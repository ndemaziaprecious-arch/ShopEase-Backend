package com.commerce.backend.cart.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.cart.entity.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {
    Optional<CartItem> findByIdAndCart_Id(UUID itemId, UUID cartId);
    Optional<CartItem> findByCart_IdAndProduct_Id(UUID cartId, UUID productId);
}
