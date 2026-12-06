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

    private static final String GOOGLE_TOKEN_URL =
            "https://oauth2.googleapis.com/token";

    private static final String GMAIL_SEND_URL =
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String senderEmail;

    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationTokenRepository tokenRepository,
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

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Google OAuth token request failed. HTTP status: "
                                + response.statusCode()
                                + ". Response: " + response.body()
                );
            }

            Map<?, ?> responseData =
                    objectMapper.readValue(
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

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Google authentication was interrupted.",
                    exception
            );

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Could not communicate with Google OAuth.",
                    exception
            );
        }
    }

    private void sendEmail(
            String recipient,
            String subject,
            String emailText) {

        try {

            String accessToken = getGoogleAccessToken();

            String mimeMessage =
                    "From: ShopEase <" + senderEmail + ">\r\n" +
                    "To: " + recipient + "\r\n" +
                    "Subject: " + subject + "\r\n" +
                    "MIME-Version: 1.0\r\n" +
                    "Content-Type: text/plain; charset=UTF-8\r\n" +
                    "Content-Transfer-Encoding: base64\r\n" +
                    "\r\n" +
                    Base64.getMimeEncoder().encodeToString(
                            emailText.getBytes(StandardCharsets.UTF_8)
                    );

            String encodedMessage =
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(
                                    mimeMessage.getBytes(StandardCharsets.UTF_8)
                            );

            Map<String, String> payload =
                    Map.of("raw", encodedMessage);

            String requestBody =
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
                            HttpRequest.BodyPublishers.ofString(requestBody)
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
                        "Gmail email delivery failed. HTTP status: "
                                + response.statusCode()
                                + ". Response: " + response.body()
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
                    "Could not communicate with Gmail.",
                    exception
            );
        }
    }

    private String encode(String value) {

        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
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