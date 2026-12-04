package com.commerce.backend.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@ConditionalOnProperty(name = "app.notifications.email-enabled", havingValue = "true")
public class NotificationMailer {
    private final JavaMailSender mailSender;
    private final String from;
    public NotificationMailer(JavaMailSender mailSender, @Value("${app.notifications.from:}") String from) { this.mailSender=mailSender; this.from=from; }
    @Async
    @TransactionalEventListener
    public void sendAfterCommit(NotificationEmailEvent event) {
        if (event.recipient() == null || event.recipient().isBlank()) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (from != null && !from.isBlank()) message.setFrom(from);
            message.setTo(event.recipient()); message.setSubject(event.subject()); message.setText(event.message());
            mailSender.send(message);
        } catch (MailException ignored) {
            // Email delivery must not roll back a committed order or notification.
        }
    }
}
