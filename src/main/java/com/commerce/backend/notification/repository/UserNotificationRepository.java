package com.commerce.backend.notification.repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.commerce.backend.notification.entity.UserNotification;
public interface UserNotificationRepository extends JpaRepository<UserNotification, UUID> {
    List<UserNotification> findTop100ByUser_IdOrderByCreatedAtDesc(UUID userId);
    Optional<UserNotification> findByIdAndUser_Id(UUID id, UUID userId);
    long countByUser_IdAndReadAtIsNull(UUID userId);
}
