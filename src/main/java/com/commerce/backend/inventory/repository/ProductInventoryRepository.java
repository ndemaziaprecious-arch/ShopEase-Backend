package com.commerce.backend.inventory.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import jakarta.persistence.LockModeType;
import com.commerce.backend.inventory.entity.ProductInventory;

public interface ProductInventoryRepository extends JpaRepository<ProductInventory, UUID> {
    Optional<ProductInventory> findByProductId(UUID productId);
    List<ProductInventory> findByProduct_SellerIdOrderByUpdatedAtAsc(UUID sellerId);
    @Query("select i from ProductInventory i where (i.stockOnHand - i.reservedQuantity) <= i.lowStockThreshold order by i.updatedAt asc")
    List<ProductInventory> findLowStock();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from ProductInventory i where i.productId = :productId")
    Optional<ProductInventory> findByProductIdForUpdate(@Param("productId") UUID productId);
}
