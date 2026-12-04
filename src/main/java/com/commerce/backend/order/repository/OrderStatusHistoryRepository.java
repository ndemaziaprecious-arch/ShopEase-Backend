package com.commerce.backend.order.repository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.order.entity.OrderStatusHistory;
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, UUID> {
    List<OrderStatusHistory> findByOrder_IdOrderByCreatedAtAsc(UUID orderId);
}
