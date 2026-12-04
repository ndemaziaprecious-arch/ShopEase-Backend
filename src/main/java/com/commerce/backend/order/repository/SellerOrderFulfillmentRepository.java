package com.commerce.backend.order.repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.order.entity.SellerOrderFulfillment;
public interface SellerOrderFulfillmentRepository extends JpaRepository<SellerOrderFulfillment, UUID> {
    List<SellerOrderFulfillment> findBySellerIdOrderByUpdatedAtDesc(UUID sellerId);
    Optional<SellerOrderFulfillment> findByOrder_IdAndSellerId(UUID orderId, UUID sellerId);
}
