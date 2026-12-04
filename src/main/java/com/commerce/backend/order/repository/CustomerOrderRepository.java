package com.commerce.backend.order.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.order.entity.OrderStatus;
import java.math.BigDecimal;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {
    Optional<CustomerOrder> findByIdAndCustomer_Id(UUID id, UUID customerId);
    Optional<CustomerOrder> findByOrderNumberAndCustomer_Id(String orderNumber, UUID customerId);
    List<CustomerOrder> findByCustomer_IdOrderByCreatedAtDesc(UUID customerId);
    long countByStatus(OrderStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findByIdForUpdate(@Param("id") UUID id);
    @Query("select count(distinct o.id) from CustomerOrder o join o.items i where i.sellerId = :sellerId and o.status = :status")
    long countOrdersForSellerByStatus(@Param("sellerId") UUID sellerId, @Param("status") OrderStatus status);
    @Query("select coalesce(sum(i.lineTotalXaf), 0) from CustomerOrderItem i where i.sellerId = :sellerId and i.order.status = com.commerce.backend.order.entity.OrderStatus.DELIVERED")
    BigDecimal sumDeliveredSalesForSeller(@Param("sellerId") UUID sellerId);
    @Query("select distinct o from CustomerOrder o join o.items i where i.sellerId = :sellerId order by o.createdAt desc")
    List<CustomerOrder> findOrdersForSeller(@Param("sellerId") UUID sellerId);
}
