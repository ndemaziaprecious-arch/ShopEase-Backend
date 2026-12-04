package com.commerce.backend.product.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.product.entity.CloudinaryCleanupJob;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Add inside the repository interface:


@Repository
public interface CloudinaryCleanupJobRepository
        extends JpaRepository<CloudinaryCleanupJob, UUID> {

    List<CloudinaryCleanupJob>
            findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                    String status,
                    Instant currentTime,
                    Pageable pageable
            );

            @Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
        SELECT j FROM CloudinaryCleanupJob j
        WHERE j.id = :jobId
        """)
java.util.Optional<CloudinaryCleanupJob> findByIdForUpdate(
        @Param("jobId") java.util.UUID jobId
);
}