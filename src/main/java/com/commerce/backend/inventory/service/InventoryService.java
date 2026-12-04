package com.commerce.backend.inventory.service;

import java.time.Instant;
import java.util.UUID;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.commerce.backend.inventory.dto.InventoryResponseDto;
import com.commerce.backend.inventory.dto.InventoryUpdateRequestDto;
import com.commerce.backend.inventory.entity.InventoryReservation;
import com.commerce.backend.inventory.entity.ProductInventory;
import com.commerce.backend.inventory.entity.ReservationStatus;
import com.commerce.backend.inventory.repository.InventoryReservationRepository;
import com.commerce.backend.inventory.repository.ProductInventoryRepository;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.repository.ProductRepository;

@Service
public class InventoryService {
    private final ProductInventoryRepository inventoryRepository;
    private final InventoryReservationRepository reservationRepository;
    private final ProductRepository productRepository;
    public InventoryService(ProductInventoryRepository inventoryRepository, InventoryReservationRepository reservationRepository, ProductRepository productRepository) {
        this.inventoryRepository = inventoryRepository; this.reservationRepository = reservationRepository; this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public InventoryResponseDto get(UUID productId) {
        ProductInventory inventory = inventoryRepository.findByProductId(productId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory record not found."));
        return toDto(inventory);
    }

    @Transactional(readOnly = true)
    public List<InventoryResponseDto> getLowStock() {
        return inventoryRepository.findLowStock().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryResponseDto> getSellerInventory(UUID sellerId) {
        return inventoryRepository.findByProduct_SellerIdOrderByUpdatedAtAsc(sellerId).stream().map(this::toDto).toList();
    }

    @Transactional
    public InventoryResponseDto update(UUID productId, InventoryUpdateRequestDto request) {
        ProductInventory inventory = inventoryRepository.findByProductIdForUpdate(productId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory record not found."));
        if (request.stockOnHand() < inventory.getReservedQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock cannot be lower than the quantity currently reserved.");
        }
        inventory.setStockOnHand(request.stockOnHand()); inventory.setLowStockThreshold(request.lowStockThreshold());
        return toDto(inventory);
    }

    @Transactional
    public void reserve(CustomerOrder order, Product product, int quantity, Instant expiresAt) {
        ProductInventory inventory = inventoryRepository.findByProductIdForUpdate(product.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Inventory has not been initialized for product " + product.getName()));
        if (quantity > inventory.getAvailableQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock for product: " + product.getName());
        }
        inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);
        InventoryReservation reservation = new InventoryReservation();
        reservation.setOrder(order); reservation.setProduct(product); reservation.setQuantity(quantity);
        reservation.setReservedUntil(expiresAt); reservation.setStatus(ReservationStatus.RESERVED);
        reservationRepository.save(reservation);
    }

    @Transactional
    public void commitOrder(UUID orderId) {
        var reservations = reservationRepository.findByOrder_IdAndStatus(orderId, ReservationStatus.RESERVED);
        for (InventoryReservation reservation : reservations) {
            ProductInventory inventory = inventoryRepository.findByProductIdForUpdate(reservation.getProduct().getId())
                .orElseThrow(() -> new IllegalStateException("Missing inventory row."));
            if (inventory.getReservedQuantity() < reservation.getQuantity() || inventory.getStockOnHand() < reservation.getQuantity()) {
                throw new IllegalStateException("Inventory reservation is inconsistent for product " + reservation.getProduct().getId());
            }
            inventory.setStockOnHand(inventory.getStockOnHand() - reservation.getQuantity());
            inventory.setReservedQuantity(inventory.getReservedQuantity() - reservation.getQuantity());
            reservation.setStatus(ReservationStatus.COMMITTED);
        }
    }

    @Transactional
    public void releaseOrder(UUID orderId, boolean restoreCommittedStock) {
        var reservations = reservationRepository.findByOrder_IdAndStatus(orderId, ReservationStatus.RESERVED);
        for (InventoryReservation reservation : reservations) {
            ProductInventory inventory = inventoryRepository.findByProductIdForUpdate(reservation.getProduct().getId())
                .orElseThrow(() -> new IllegalStateException("Missing inventory row."));
            inventory.setReservedQuantity(Math.max(0, inventory.getReservedQuantity() - reservation.getQuantity()));
            reservation.setStatus(ReservationStatus.RELEASED);
        }
        if (restoreCommittedStock) {
            var committed = reservationRepository.findByOrder_IdAndStatus(orderId, ReservationStatus.COMMITTED);
            for (InventoryReservation reservation : committed) {
                ProductInventory inventory = inventoryRepository.findByProductIdForUpdate(reservation.getProduct().getId())
                    .orElseThrow(() -> new IllegalStateException("Missing inventory row."));
                inventory.setStockOnHand(inventory.getStockOnHand() + reservation.getQuantity());
                reservation.setStatus(ReservationStatus.RELEASED);
            }
        }
    }

    private InventoryResponseDto toDto(ProductInventory i) {
        String name = i.getProduct() == null ? null : i.getProduct().getName();
        return new InventoryResponseDto(i.getProductId(), name, i.getStockOnHand(), i.getReservedQuantity(),
                i.getAvailableQuantity(), i.getLowStockThreshold(), i.getAvailableQuantity() <= i.getLowStockThreshold(), i.getUpdatedAt());
    }
}
