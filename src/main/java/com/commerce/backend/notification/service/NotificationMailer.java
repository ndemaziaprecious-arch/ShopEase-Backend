
package com.commerce.backend.notification.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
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

    private static final String GOOGLE_TOKEN_URL =
            "https://oauth2.googleapis.com/token";

    private static final String GMAIL_SEND_URL =
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";

    private final ObjectMapper objectMapper;
    private final String senderEmail;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    public NotificationMailer(
            ObjectMapper objectMapper,
            @Value("${gmail.sender-email}") String senderEmail,
            @Value("${gmail.client-id}") String clientId,
            @Value("${gmail.client-secret}") String clientSecret,
            @Value("${gmail.refresh-token}") String refreshToken) {

        this.objectMapper = objectMapper;
        this.senderEmail = senderEmail;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
    }

    @Async
    @TransactionalEventListener
    public void sendAfterCommit(NotificationEmailEvent event) {

        if (event.recipient() == null ||
                event.recipient().isBlank()) {
            return;
        }

        try {

            String accessToken = getGoogleAccessToken();

            String mimeMessage =
                    "From: ShopEase <" + senderEmail + ">\r\n"
                    + "To: " + event.recipient() + "\r\n"
                    + "Subject: " + event.subject() + "\r\n"
                    + "MIME-Version: 1.0\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n"
                    + "Content-Transfer-Encoding: base64\r\n"
                    + "\r\n"
                    + Base64.getMimeEncoder().encodeToString(
                            event.message().getBytes(StandardCharsets.UTF_8)
                    );

            String encodedMessage =
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(
                                    mimeMessage.getBytes(StandardCharsets.UTF_8)
                            );

            Map<String, String> payload =
                    Map.of("raw", encodedMessage);

            String jsonPayload =
                    objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GMAIL_SEND_URL))
                    .header(
                            "Authorization",
                            "Bearer " + accessToken
                    )
                    .header(
                            "Content-Type",
                            "application/json"
                    )
                    .POST(
                            HttpRequest.BodyPublishers.ofString(jsonPayload)
                    )
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {

                System.err.println(
                        "Notification email failed. Gmail HTTP status: "
                                + response.statusCode()
                                + ". Response: " + response.body()
                );
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.err.println(
                    "Notification email sending was interrupted."
            );

        } catch (Exception e) {

            System.err.println(
                    "Unable to send notification email: " + e.getMessage()
            );
        }
    }

    private String getGoogleAccessToken() throws Exception {

        String formData =
                "client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret)
                + "&refresh_token=" + encode(refreshToken)
                + "&grant_type=refresh_token";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(GOOGLE_TOKEN_URL))
                .header(
                        "Content-Type",
                        "application/x-www-form-urlencoded"
                )
                .POST(
                        HttpRequest.BodyPublishers.ofString(formData)
                )
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 ||
                response.statusCode() >= 300) {

            throw new IllegalStateException(
                    "Google OAuth failed. HTTP status: "
                            + response.statusCode()
                            + ". Response: " + response.body()
            );
        }

        Map<?, ?> responseData = objectMapper.readValue(
                response.body(),
                Map.class
        );

        Object accessToken = responseData.get("access_token");

        if (accessToken == null) {
            throw new IllegalStateException(
                    "Google did not return an access token."
            );
        }

        return accessToken.toString();
    }

    private String encode(String value) {

        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
    }
}
