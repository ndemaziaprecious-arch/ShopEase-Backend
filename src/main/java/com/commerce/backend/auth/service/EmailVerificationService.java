package com.commerce.backend.auth.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.commerce.backend.auth.dto.ConfirmEmailVerificationDto;
import com.commerce.backend.auth.entity.EmailVerificationToken;
import com.commerce.backend.auth.repository.EmailVerificationTokenRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserStatus;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class EmailVerificationService {

    private static final String RESEND_API_URL =
            "https://api.resend.com/emails";

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final String resendApiKey;
    private final String fromEmail;

    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            @Value("${resend.api-key:}") String resendApiKey,
            @Value("${resend.from-email:onboarding@resend.dev}") String fromEmail) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.resendApiKey = resendApiKey;
        this.fromEmail = fromEmail;

        this.httpClient = HttpClient.newHttpClient();
    }

    @Transactional
    public void sendVerificationCode(String email) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElse(null);

        if (user == null || user.isEmailVerified()) {
            return;
        }

        if (resendApiKey == null || resendApiKey.isBlank()) {
            throw new IllegalStateException(
                    "Resend API key is not configured."
            );
        }

        tokenRepository.deleteByUser_Id(user.getId());

        String code = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        EmailVerificationToken token =
                new EmailVerificationToken();

        token.setUser(user);
        token.setTokenHash(passwordEncoder.encode(code));
        token.setExpiresAt(
                Instant.now().plus(10, ChronoUnit.MINUTES)
        );

        tokenRepository.save(token);

        String emailText =
                "Hello " + user.getFirstName() + ",\n\n" +
                "Welcome to ShopEase!\n\n" +
                "Your email verification code is: " + code +
                "\n\nThis code expires in 10 minutes." +
                "\n\nIf you did not create a ShopEase account, " +
                "you can ignore this email.";

        sendEmail(
                user.getEmail(),
                "ShopEase Email Verification",
                emailText
        );
    }

    private void sendEmail(
            String recipient,
            String subject,
            String emailText) {

        try {

            Map<String, Object> emailData = Map.of(
                    "from", "ShopEase <" + fromEmail + ">",
                    "to", List.of(recipient),
                    "subject", subject,
                    "text", emailText
            );

            String requestBody =
                    objectMapper.writeValueAsString(emailData);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RESEND_API_URL))
                    .header(
                            "Authorization",
                            "Bearer " + resendApiKey
                    )
                    .header(
                            "Content-Type",
                            "application/json"
                    )
                    .POST(
                            HttpRequest.BodyPublishers.ofString(
                                    requestBody
                            )
                    )
                    .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Resend email delivery failed. HTTP status: "
                                + response.statusCode()
                                + ". Response: "
                                + response.body()
                );
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Email sending was interrupted.",
                    exception
            );

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Could not communicate with Resend.",
                    exception
            );
        }
    }

    @Transactional
    public void verifyEmail(ConfirmEmailVerificationDto request) {

        String normalizedEmail =
                request.getEmail().trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid verification request"
                        )
                );

        if (user.isEmailVerified()) {
            throw new IllegalArgumentException(
                    "Email is already verified"
            );
        }

        EmailVerificationToken token = tokenRepository
                .findTopByUser_IdAndUsedAtIsNullOrderByCreatedAtDesc(
                        user.getId()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid or expired verification code"
                        )
                );

        if (token.getAttempts() >= 5) {
            throw new IllegalArgumentException(
                    "Too many incorrect attempts. Request a new code."
            );
        }

        if (Instant.now().isAfter(token.getExpiresAt())) {
            throw new IllegalArgumentException(
                    "Verification code has expired"
            );
        }

        boolean codeMatches = passwordEncoder.matches(
                request.getCode(),
                token.getTokenHash()
        );

        if (!codeMatches) {
            token.setAttempts(token.getAttempts() + 1);

            throw new IllegalArgumentException(
                    "Incorrect verification code"
            );
        }

        token.setUsedAt(Instant.now());

        user.setEmailVerified(true);
        user.setAccountStatus(UserStatus.ACTIVE);

        userRepository.save(user);
        tokenRepository.save(token);
    }
}