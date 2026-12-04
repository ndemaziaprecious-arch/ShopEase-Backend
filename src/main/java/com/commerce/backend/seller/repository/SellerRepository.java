package com.commerce.backend.seller.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.entity.SellerStatus;

@Repository
public interface SellerRepository extends JpaRepository<Seller, UUID> {

    Optional<Seller> findByUser_Id(UUID userId);

    boolean existsByUser_Id(UUID userId);

    List<Seller> findByStatusOrderByCreatedAtDesc(SellerStatus status);

    List<Seller> findAllByOrderByCreatedAtDesc();

    long countByStatus(SellerStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
    SELECT s FROM Seller s
    WHERE s.id = :sellerId
    """)
Optional<Seller> findByIdForUpdate(
        @Param("sellerId") UUID sellerId
);
}