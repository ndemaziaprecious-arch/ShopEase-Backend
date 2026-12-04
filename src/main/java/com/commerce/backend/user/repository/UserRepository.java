package com.commerce.backend.user.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.commerce.backend.user.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {

    // Find a user using their email address
    Optional<User> findByEmailIgnoreCase(String email);

    // Check whether an email is already registered
    boolean existsByEmailIgnoreCase(String email);

}