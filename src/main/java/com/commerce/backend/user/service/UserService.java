package com.commerce.backend.user.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.user.dto.UpdateUserProfileRequestDto;
import com.commerce.backend.user.entity.Role;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserRole;
import com.commerce.backend.user.entity.UserRoleId;
import com.commerce.backend.user.mapper.UserMapper;
import com.commerce.backend.user.repository.RoleRepository;
import com.commerce.backend.user.repository.UserRepository;
import com.commerce.backend.user.repository.UserRoleRepository;
import com.commerce.backend.user.dto.UserResponseDto;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            UserMapper userMapper) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.userMapper = userMapper;
    }

    public User findById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
    }

    public User findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmailIgnoreCase(email);
    }

    @Transactional
    public void assignRole(UUID userId, String roleName) {

        User user = findById(userId);

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() ->
                        new IllegalArgumentException("Role not found"));

        if (userRoleRepository.countByUser_IdAndRole_Name(
                userId, roleName) > 0) {
            return;
        }

        UserRole userRole = new UserRole();
        userRole.setId(new UserRoleId(userId, role.getId()));
        userRole.setUser(user);
        userRole.setRole(role);

        userRoleRepository.save(userRole);
    }

    public boolean hasRole(UUID userId, String roleName) {
        return userRoleRepository.countByUser_IdAndRole_Name(
                userId, roleName) > 0;
    }

    public long countUsers() {
        return userRepository.count();
    }

    public List<UserRole> findUserRoles(UUID userId) {
        return userRoleRepository.findByUser_Id(userId);
    }

    @Transactional
    public UserResponseDto updateProfile(
            UUID userId,
            UpdateUserProfileRequestDto request) {

        User user = findById(userId);

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setPhoneNumber(
                request.getPhoneNumber() == null
                        || request.getPhoneNumber().isBlank()
                        ? null
                        : request.getPhoneNumber().trim()
        );

        User updatedUser = userRepository.save(user);

        return userMapper.toResponseDto(updatedUser);
    }
}