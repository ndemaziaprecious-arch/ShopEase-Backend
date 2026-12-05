package com.commerce.backend.auth.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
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

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final String resendApiKey;
    private final String resendFromEmail;

    private final SecureRandom secureRandom = new SecureRandom();

    private final HttpClient httpClient = HttpClient.newHttpClient();

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            @Value("${resend.api-key}") String resendApiKey,
            @Value("${resend.from-email:onboarding@resend.dev}") String resendFromEmail) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.resendApiKey = resendApiKey;
        this.resendFromEmail = resendFromEmail;
    }

    @Transactional
    public void requestPasswordReset(String email) {

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElse(null);

        // Do not reveal whether an email is registered.
        if (user == null) {
            return;
        }

        // Remove previous reset requests for this user.
        tokenRepository.deleteByUser_Id(user.getId());

        // Generate a cryptographically secure six-digit code.
        String code = String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        PasswordResetToken token = new PasswordResetToken();

        token.setUser(user);
        token.setTokenHash(passwordEncoder.encode(code));
        token.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));

        tokenRepository.save(token);

        // Send the password reset code through Resend.
        sendPasswordResetEmail(user, code);
    }

    private void sendPasswordResetEmail(User user, String code) {

        try {
            String emailText =
                    "Hello " + user.getFirstName() + ",\n\n"
                    + "Your ShopEase password reset code is: " + code + "\n\n"
                    + "This code expires in 10 minutes.\n"
                    + "Do not share this code with anyone.\n\n"
                    + "If you did not request a password reset, ignore this email.";

            Map<String, Object> emailPayload = Map.of(
                    "from", resendFromEmail,
                    "to", List.of(user.getEmail()),
                    "subject", "ShopEase Password Reset",
                    "text", emailText
            );

            String jsonPayload = objectMapper.writeValueAsString(emailPayload);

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
                throw new IllegalStateException(
                        "Resend email request failed. HTTP status: "
                        + response.statusCode()
                        + ". Response: "
                        + response.body()
                );
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Password reset email sending was interrupted.", e
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to send password reset email through Resend.", e
            );
        }
    }
}