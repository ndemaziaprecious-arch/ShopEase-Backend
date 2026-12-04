package com.commerce.backend.auth.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.auth.dto.ConfirmEmailVerificationDto;
import com.commerce.backend.auth.entity.EmailVerificationToken;
import com.commerce.backend.auth.repository.EmailVerificationTokenRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserStatus;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class EmailVerificationService {

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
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

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(user.getEmail());
        message.setSubject("ShopEase Email Verification");

        message.setText(
                "Hello " + user.getFirstName() + ",\n\n" +
                "Welcome to ShopEase!\n\n" +
                "Your email verification code is: " + code +
                "\n\nThis code expires in 10 minutes." +
                "\n\nIf you did not create a ShopEase account, " +
                "you can ignore this email."
        );

        mailSender.send(message);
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