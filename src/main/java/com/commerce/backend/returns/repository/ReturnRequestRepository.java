package com.commerce.backend.returns.repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.returns.entity.ReturnRequest;
import com.commerce.backend.returns.entity.ReturnStatus;
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, UUID> {
    List<ReturnRequest> findByCustomer_IdOrderByRequestedAtDesc(UUID customerId);
    List<ReturnRequest> findByStatusOrderByRequestedAtAsc(ReturnStatus status);
    Optional<ReturnRequest> findByIdAndCustomer_Id(UUID id, UUID customerId);
    long countByStatus(ReturnStatus status);
    boolean existsByOrder_IdAndCustomer_IdAndStatusIn(UUID orderId, UUID customerId, List<ReturnStatus> statuses);
}
