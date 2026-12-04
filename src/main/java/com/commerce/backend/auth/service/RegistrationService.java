package com.commerce.backend.auth.service;

import java.util.Locale;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.auth.dto.RegisterRequestDto;
import com.commerce.backend.common.exception.EmailAlreadyExistsException;
import com.commerce.backend.user.dto.UserResponseDto;
import com.commerce.backend.user.entity.Role;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserRole;
import com.commerce.backend.user.entity.UserRoleId;
import com.commerce.backend.user.entity.UserStatus;
import com.commerce.backend.user.mapper.UserMapper;
import com.commerce.backend.user.repository.RoleRepository;
import com.commerce.backend.user.repository.UserRepository;
import com.commerce.backend.user.repository.UserRoleRepository;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final EmailVerificationService emailVerificationService;

    public RegistrationService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            EmailVerificationService emailVerificationService) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public UserResponseDto registerCustomer(RegisterRequestDto request) {

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException(
                    "An account with this email already exists"
            );
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException(
                        "CUSTOMER role has not been configured"
                ));

        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        String phoneNumber = request.getPhoneNumber();
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            user.setPhoneNumber(phoneNumber.trim());
        }

        user.setEmailVerified(false);
        user.setAccountStatus(UserStatus.PENDING);

        User savedUser;
        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException(
                    "An account with this email already exists"
            );
        }

        UUID userId = savedUser.getId();

        UserRole userRole = new UserRole();
        UserRoleId userRoleId = new UserRoleId(userId, customerRole.getId());
        userRole.setId(userRoleId);
        userRole.setUser(savedUser);
        userRole.setRole(customerRole);
        userRoleRepository.save(userRole);

        emailVerificationService.sendVerificationCode(savedUser.getEmail());

        return userMapper.toResponseDto(savedUser);
    }
}