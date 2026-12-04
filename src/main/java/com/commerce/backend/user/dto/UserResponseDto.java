package com.commerce.backend.user.dto;

import java.time.Instant;
import java.util.UUID;

import com.commerce.backend.user.entity.UserStatus;

public class UserResponseDto {

    private UUID id;

    private String firstName;

    private String lastName;

    private String email;

    private String phoneNumber;

    private boolean emailVerified;

    private UserStatus accountStatus;

    private Instant createdAt;


    public UserResponseDto() {
    }


    public UserResponseDto(
            UUID id,
            String firstName,
            String lastName,
            String email,
            String phoneNumber,
            boolean emailVerified,
            UserStatus accountStatus,
            Instant createdAt) {

        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.emailVerified = emailVerified;
        this.accountStatus = accountStatus;
        this.createdAt = createdAt;
    }


    public UUID getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public UserStatus getAccountStatus() {
        return accountStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

}