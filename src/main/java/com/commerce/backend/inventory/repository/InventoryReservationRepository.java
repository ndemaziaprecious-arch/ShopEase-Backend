package com.commerce.backend.inventory.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.inventory.entity.InventoryReservation;
import com.commerce.backend.inventory.entity.ReservationStatus;
import java.time.Instant;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, UUID> {
    List<InventoryReservation> findByOrder_IdAndStatus(UUID orderId, ReservationStatus status);
    List<InventoryReservation> findByStatusAndReservedUntilBefore(ReservationStatus status, Instant now);
}
