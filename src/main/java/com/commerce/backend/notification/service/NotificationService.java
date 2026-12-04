package com.commerce.backend.notification.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.commerce.backend.notification.dto.NotificationResponseDto;
import com.commerce.backend.notification.entity.UserNotification;
import com.commerce.backend.notification.repository.UserNotificationRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class NotificationService {
    private final UserNotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    public NotificationService(UserNotificationRepository notificationRepository, UserRepository userRepository, ApplicationEventPublisher eventPublisher) {
        this.notificationRepository = notificationRepository; this.userRepository = userRepository; this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void notifyUser(UUID userId, String type, String title, String message, String resourceType, UUID resourceId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;
        UserNotification n = new UserNotification();
        n.setUser(user); n.setNotificationType(type); n.setTitle(title); n.setMessage(message);
        n.setResourceType(resourceType); n.setResourceId(resourceId);
        notificationRepository.save(n);
        eventPublisher.publishEvent(new NotificationEmailEvent(user.getEmail(), title, message));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponseDto> list(UUID userId) {
        return notificationRepository.findTop100ByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) { return notificationRepository.countByUser_IdAndReadAtIsNull(userId); }

    @Transactional
    public NotificationResponseDto markRead(UUID userId, UUID notificationId) {
        UserNotification n = notificationRepository.findByIdAndUser_Id(notificationId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        if (n.getReadAt() == null) n.setReadAt(Instant.now());
        return toDto(n);
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notificationRepository.findTop100ByUser_IdOrderByCreatedAtDesc(userId).forEach(n -> {
            if (n.getReadAt() == null) n.setReadAt(Instant.now());
        });
    }

    private NotificationResponseDto toDto(UserNotification n) {
        return new NotificationResponseDto(n.getId(), n.getNotificationType(), n.getTitle(), n.getMessage(),
                n.getResourceType(), n.getResourceId(), n.getReadAt() != null, n.getCreatedAt());
    }
}
