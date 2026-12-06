
package com.commerce.backend.auth.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.auth.entity.PasswordResetToken;
import com.commerce.backend.auth.repository.PasswordResetTokenRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class PasswordResetService {

    private static final String GOOGLE_TOKEN_URL =
            "https://oauth2.googleapis.com/token";

    private static final String GMAIL_SEND_URL =
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String senderEmail;

    private final SecureRandom secureRandom = new SecureRandom();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            @Value("${gmail.client-id}") String clientId,
            @Value("${gmail.client-secret}") String clientSecret,
            @Value("${gmail.refresh-token}") String refreshToken,
            @Value("${gmail.sender-email}") String senderEmail) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.senderEmail = senderEmail;
    }

    @Transactional
    public void requestPasswordReset(String email) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElse(null);

        // Do not reveal whether an email is registered.
        if (user == null) {
            return;
        }

        // Remove previous reset requests.
        tokenRepository.deleteByUser_Id(user.getId());

        // Generate a secure six-digit code.
        String code = String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        PasswordResetToken token = new PasswordResetToken();

        token.setUser(user);
        token.setTokenHash(passwordEncoder.encode(code));
        token.setExpiresAt(
                Instant.now().plus(10, ChronoUnit.MINUTES)
        );

        tokenRepository.save(token);

        sendPasswordResetEmail(user, code);
    }

    private String getGoogleAccessToken() {

        try {

            String formData =
                    "client_id=" + encode(clientId) +
                    "&client_secret=" + encode(clientSecret) +
                    "&refresh_token=" + encode(refreshToken) +
                    "&grant_type=refresh_token";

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
                        "Google OAuth request failed. HTTP status: "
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

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Google authentication was interrupted.",
                    e
            );

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Could not communicate with Google OAuth.",
                    e
            );
        }
    }

    private void sendPasswordResetEmail(User user, String code) {

        try {

            String emailText =
                    "Hello " + user.getFirstName() + ",\n\n"
                    + "Your ShopEase password reset code is: "
                    + code + "\n\n"
                    + "This code expires in 10 minutes.\n"
                    + "Do not share this code with anyone.\n\n"
                    + "If you did not request a password reset, "
                    + "ignore this email.";

            String mimeMessage =
                    "From: ShopEase <" + senderEmail + ">\r\n"
                    + "To: " + user.getEmail() + "\r\n"
                    + "Subject: ShopEase Password Reset\r\n"
                    + "MIME-Version: 1.0\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n"
                    + "Content-Transfer-Encoding: base64\r\n"
                    + "\r\n"
                    + Base64.getMimeEncoder().encodeToString(
                            emailText.getBytes(StandardCharsets.UTF_8)
                    );

            String encodedMessage =
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(
                                    mimeMessage.getBytes(
                                            StandardCharsets.UTF_8
                                    )
                            );

            Map<String, String> payload =
                    Map.of("raw", encodedMessage);

            String jsonPayload =
                    objectMapper.writeValueAsString(payload);

            String accessToken = getGoogleAccessToken();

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
                            HttpRequest.BodyPublishers.ofString(
                                    jsonPayload
                            )
                    )
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Gmail email delivery failed. HTTP status: "
                                + response.statusCode()
                                + ". Response: " + response.body()
                );
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Password reset email sending was interrupted.",
                    e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Unable to send password reset email through Gmail.",
                    e
            );
        }
    }

    private String encode(String value) {

        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
    }
}
