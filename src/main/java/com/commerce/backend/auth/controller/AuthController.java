package com.commerce.backend.auth.controller;

import com.commerce.backend.auth.dto.RegisterRequestDto;
import com.commerce.backend.auth.service.RegistrationService;
import com.commerce.backend.user.dto.UserResponseDto;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registrationService;

    public AuthController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponseDto> registerCustomer(
            @Valid @RequestBody RegisterRequestDto request) {

        UserResponseDto registeredUser =
                registrationService.registerCustomer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(registeredUser);
    }
}