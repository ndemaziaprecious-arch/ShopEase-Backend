package com.commerce.backend.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.commerce.backend.user.entity.Role;

public interface RoleRepository extends JpaRepository<Role, Short> {

    // Find a role by its name
    Optional<Role> findByName(String name);

    // Check whether a role exists
    boolean existsByName(String name);

}