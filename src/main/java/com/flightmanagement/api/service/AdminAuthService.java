package com.flightmanagement.api.service;

import com.flightmanagement.api.config.SecurityConfig;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminAuthService {
    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
    private static final long TTL = 900;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);
    private final String username;
    private final String passwordHash;
    private final JwtEncoder encoder;

    public AdminAuthService(JwtEncoder encoder,
            @Value("${APP_ADMIN_USERNAME:admin}") String username,
            @Value("${APP_ADMIN_PASSWORD:}") String password) {
        this.encoder = encoder;
        this.username = username;
        if (!password.isEmpty() && (username.isBlank() || password.length() < 16 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72)) {
            throw new IllegalStateException("Admin password must be at least 16 characters and at most 72 UTF-8 bytes; username must not be blank.");
        }
        this.passwordHash = password.isEmpty() ? null : bcrypt.encode(password);
    }

    public TokenResponse login(String suppliedUsername, String suppliedPassword) {
        if (passwordHash == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Admin login is not configured");
        }
        boolean passwordMatches = suppliedPassword != null &&
                suppliedPassword.getBytes(StandardCharsets.UTF_8).length <= 72 &&
                bcrypt.matches(suppliedPassword, passwordHash);
        if (!passwordMatches || !username.equals(suppliedUsername)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER).audience(List.of(SecurityConfig.AUDIENCE))
                .subject(username).issuedAt(now).expiresAt(now.plusSeconds(TTL))
                .claim("scope", "admin").build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", TTL);
    }
}
