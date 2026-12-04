package com.commerce.backend.user.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.user.entity.UserRole;
import com.commerce.backend.user.entity.UserRoleId;

@Repository
public interface UserRoleRepository
        extends JpaRepository<UserRole, UserRoleId> {

    List<UserRole> findByUser_Id(UUID userId);

    long countByUser_IdAndRole_Name(UUID userId, String roleName);
}