package com.commerce.backend.notification.entity;

import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.user.entity.User;
import jakarta.persistence.*;

@Entity @Table(name="user_notifications")
public class UserNotification {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private User user;
    @Column(name="notification_type", nullable=false, length=50) private String notificationType;
    @Column(nullable=false, length=160) private String title;
    @Column(nullable=false, length=1000) private String message;
    @Column(name="resource_type", length=40) private String resourceType;
    @Column(name="resource_id") private UUID resourceId;
    @Column(name="read_at") private Instant readAt;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @PrePersist void onCreate(){createdAt=Instant.now();}
    public UUID getId(){return id;} public User getUser(){return user;} public void setUser(User v){user=v;}
    public String getNotificationType(){return notificationType;} public void setNotificationType(String v){notificationType=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getMessage(){return message;} public void setMessage(String v){message=v;}
    public String getResourceType(){return resourceType;} public void setResourceType(String v){resourceType=v;}
    public UUID getResourceId(){return resourceId;} public void setResourceId(UUID v){resourceId=v;}
    public Instant getReadAt(){return readAt;} public void setReadAt(Instant v){readAt=v;}
    public Instant getCreatedAt(){return createdAt;}
}
