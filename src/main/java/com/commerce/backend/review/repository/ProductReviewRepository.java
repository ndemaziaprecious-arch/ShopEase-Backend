package com.commerce.backend.review.repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.review.entity.ProductReview;
import com.commerce.backend.review.entity.ReviewStatus;
public interface ProductReviewRepository extends JpaRepository<ProductReview, UUID> {
    List<ProductReview> findByProduct_IdAndStatusOrderByCreatedAtDesc(UUID productId, ReviewStatus status);
    List<ProductReview> findByStatusOrderByCreatedAtAsc(ReviewStatus status);
    Optional<ProductReview> findByIdAndCustomer_Id(UUID id, UUID customerId);
    boolean existsByCustomer_IdAndProduct_Id(UUID customerId, UUID productId);
    long countByStatus(ReviewStatus status);
}
