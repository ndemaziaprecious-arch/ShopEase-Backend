package com.commerce.backend.inventory.service;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.commerce.backend.inventory.entity.ReservationStatus;
import com.commerce.backend.inventory.repository.InventoryReservationRepository;
import com.commerce.backend.order.entity.OrderStatus;
import com.commerce.backend.order.repository.CustomerOrderRepository;
import com.commerce.backend.order.repository.OrderPaymentRepository;
import com.commerce.backend.order.service.OrderService;

@Service
public class InventoryReservationExpiryService {
    private final InventoryReservationRepository reservationRepository;
    private final CustomerOrderRepository orderRepository;
    private final OrderPaymentRepository paymentRepository;
    private final OrderService orderService;
    public InventoryReservationExpiryService(InventoryReservationRepository reservationRepository, CustomerOrderRepository orderRepository, OrderPaymentRepository paymentRepository, OrderService orderService) {
        this.reservationRepository=reservationRepository; this.orderRepository=orderRepository; this.paymentRepository=paymentRepository; this.orderService=orderService;
    }
    @Scheduled(fixedDelayString="${orders.inventory-reservation-cleanup-interval-ms:60000}")
    @Transactional
    public void expireCheckoutReservations() {
        Set<UUID> expiredOrderIds = new LinkedHashSet<>();
        reservationRepository.findByStatusAndReservedUntilBefore(ReservationStatus.RESERVED, Instant.now())
            .forEach(r -> expiredOrderIds.add(r.getOrder().getId()));
        for (UUID orderId : expiredOrderIds) {
            var order = orderRepository.findByIdForUpdate(orderId).orElse(null);
            if (order == null || order.getStatus() != OrderStatus.PENDING_PAYMENT) continue;
            // Never release stock while an MTN request exists: the provider could still confirm it.
            if (paymentRepository.findByOrder_Id(orderId).isPresent()) continue;
            orderService.markPaymentFailed(order, "Payment was not initiated before the stock reservation expired.", null);
        }
    }
}
