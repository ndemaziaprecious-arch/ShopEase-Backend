package com.commerce.backend.auth.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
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
    private final JavaMailSender mailSender;

    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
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

        // Send the code to the customer's email.
        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(user.getEmail());
        message.setSubject("ShopEase Password Reset");
        message.setText(
                "Hello " + user.getFirstName() + ",\n\n"
                + "Your ShopEase password reset code is: " + code + "\n\n"
                + "This code expires in 10 minutes.\n"
                + "Do not share this code with anyone.\n\n"
                + "If you did not request a password reset, ignore this email."
        );

        mailSender.send(message);
    }
}