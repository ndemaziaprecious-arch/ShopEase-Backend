package com.commerce.backend.returns.repository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.returns.entity.Refund;
public interface RefundRepository extends JpaRepository<Refund, UUID> {
    Optional<Refund> findByReturnRequest_Id(UUID returnRequestId);
}
