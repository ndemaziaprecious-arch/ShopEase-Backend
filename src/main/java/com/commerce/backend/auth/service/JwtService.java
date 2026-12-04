package com.commerce.backend.auth.service;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserRole;
import com.commerce.backend.user.service.UserService;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final UserService userService;

    @Value("${app.jwt.issuer}")
    private String issuer;

    @Value("${app.jwt.expiration}")
    private long expiration;

    public JwtService(
            JwtEncoder jwtEncoder,
            UserService userService) {

        this.jwtEncoder = jwtEncoder;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public String generateAccessToken(User user) {

        Instant now = Instant.now();

        Instant expiresAt = now.plusMillis(expiration);

        List<String> roles = userService
                .findUserRoles(user.getId())
                .stream()
                .map(UserRole::getRole)
                .map(role -> role.getName())
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}