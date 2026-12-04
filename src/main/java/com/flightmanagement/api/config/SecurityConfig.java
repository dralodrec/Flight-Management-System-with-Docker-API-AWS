package com.flightmanagement.api.config;

import jakarta.servlet.DispatcherType;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    public static final String ISSUER = "https://flight-management.invalid";
    public static final String AUDIENCE = "flight-management-admin";

    @Bean
    SecretKey flightJwtKey(@Value("${APP_JWT_SECRET:}") String encoded,
                           @Value("${APP_ADMIN_PASSWORD:}") String password) {
        byte[] bytes;
        if (encoded.isBlank() && password.isEmpty()) {
            // No admin login configured. Ephemeral key; no tokens can be issued.
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            if (encoded.isBlank() || password.isEmpty()) {
                throw new IllegalStateException("Configure both APP_ADMIN_PASSWORD and APP_JWT_SECRET.");
            }
            try { bytes = Base64.getDecoder().decode(encoded); }
            catch (IllegalArgumentException ex) {
                throw new IllegalStateException("APP_JWT_SECRET must be Base64.");
            }
            if (bytes.length != 32) {
                throw new IllegalStateException("APP_JWT_SECRET must encode exactly 32 random bytes.");
            }
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey flightJwtKey) {
        return NimbusJwtEncoder.withSecretKey(flightJwtKey).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey flightJwtKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(flightJwtKey)
                .macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> requiredClaims = jwt -> {
            if (jwt.getExpiresAt() == null || jwt.getSubject() == null ||
                jwt.getAudience() == null || !jwt.getAudience().contains(AUDIENCE)) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Required token claims missing or invalid", null));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER), requiredClaims));
        return decoder;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .cors(Customizer.withDefaults())
            // Stateless bearer tokens, no browser cookie or HTTP Basic authentication.
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/**", "/actuator/health", "/actuator/health/**",
                        "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                .requestMatchers("/api/**").hasAuthority("SCOPE_admin")
                .anyRequest().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
            .build();
    }
}
