package com.commerce.backend.notification.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@ConditionalOnProperty(
        name = "app.notifications.email-enabled",
        havingValue = "true"
)
public class NotificationMailer {

    private final ObjectMapper objectMapper;
    private final String from;
    private final String resendApiKey;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    public NotificationMailer(
            ObjectMapper objectMapper,
            @Value("${app.notifications.from:onboarding@resend.dev}") String from,
            @Value("${resend.api-key}") String resendApiKey) {

        this.objectMapper = objectMapper;
        this.from = from;
        this.resendApiKey = resendApiKey;
    }

    @Async
    @TransactionalEventListener
    public void sendAfterCommit(NotificationEmailEvent event) {

        if (event.recipient() == null || event.recipient().isBlank()) {
            return;
        }

        try {
            Map<String, Object> payload = Map.of(
                    "from", from,
                    "to", List.of(event.recipient()),
                    "subject", event.subject(),
                    "text", event.message()
            );

            String jsonPayload = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.resend.com/emails"))
                    .header("Authorization", "Bearer " + resendApiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            jsonPayload,
                            StandardCharsets.UTF_8
                    ))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                System.err.println(
                        "Notification email failed. Resend HTTP status: "
                        + response.statusCode()
                        + ". Response: " + response.body()
                );
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Notification email sending was interrupted.");

        } catch (Exception e) {
            System.err.println(
                    "Unable to send notification email: " + e.getMessage()
            );
        }
    }
}