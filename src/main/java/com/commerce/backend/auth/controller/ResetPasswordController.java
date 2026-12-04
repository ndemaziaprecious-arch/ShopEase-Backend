package com.commerce.backend.auth.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.commerce.backend.auth.dto.ResetPasswordRequestDto;
import com.commerce.backend.auth.service.ResetPasswordService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class ResetPasswordController {

    private final ResetPasswordService resetPasswordService;

    public ResetPasswordController(
            ResetPasswordService resetPasswordService) {
        this.resetPasswordService = resetPasswordService;
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDto request) {

        boolean successful =
                resetPasswordService.resetPassword(request);

        if (!successful) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "message",
                            "Invalid, expired or already-used reset code."
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "message",
                "Your password has been changed successfully."
        ));
    }
}