package com.commerce.backend.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.auth.dto.EmailVerificationRequestDto;
import com.commerce.backend.auth.dto.ConfirmEmailVerificationDto;
import com.commerce.backend.auth.service.EmailVerificationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class EmailVerificationController {

    private final EmailVerificationService verificationService;

    public EmailVerificationController(
            EmailVerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping("/send-verification-code")
    public ResponseEntity<String> sendVerificationCode(
            @Valid @RequestBody EmailVerificationRequestDto request) {

        verificationService.sendVerificationCode(request.getEmail());

        return ResponseEntity.ok(
                "If the account exists and needs verification, a code will be sent."
        );
    }

    @PostMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(
            @Valid @RequestBody ConfirmEmailVerificationDto request) {

        verificationService.verifyEmail(request);

        return ResponseEntity.ok(
                "Email verified successfully. Your account is now active."
        );
    }
}