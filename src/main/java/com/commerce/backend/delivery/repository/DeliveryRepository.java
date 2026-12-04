package com.commerce.backend.delivery.repository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.delivery.entity.Delivery;
public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {
    Optional<Delivery> findByOrder_Id(UUID orderId);
    Optional<Delivery> findByTrackingCode(String trackingCode);
}
