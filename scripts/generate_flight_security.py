#!/usr/bin/env python3
"""Add the Flight API's opt-in administrator login and mandatory write authorization.
Run from the backend project root. Does not read/write credentials or change database files.
"""
from pathlib import Path
import re
import argparse
import xml.etree.ElementTree as ET

parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--dry-run',action='store_true')
args=parser.parse_args()
base=Path('src/main/java/com/flightmanagement/api')
if not (base/'FlightSystemBackendApplication.java').is_file() or not Path('pom.xml').is_file():
    raise SystemExit('Run this script from the Flight-system-backend project root.')
files={}
def add(path, code):
    files[base/path]=code.strip()+'\n'

add('config/SecurityConfig.java', r'''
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
''')
add('service/AdminAuthService.java',r'''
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
''')
add('controller/AuthController.java',r'''
package com.flightmanagement.api.controller;

import com.flightmanagement.api.service.AdminAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record LoginRequest(@NotBlank @Size(max = 128) String username,
                               @NotBlank @Size(max = 72) String password) {}
    private final AdminAuthService auth;
    public AuthController(AdminAuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    public ResponseEntity<AdminAuthService.TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(auth.login(request.username(), request.password()));
    }
}
''')
add('config/SwaggerSecurityConfig.java',r'''
package com.flightmanagement.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerSecurityConfig {
    @Bean
    OpenApiCustomizer flightBearerSecurity() {
        return api -> {
            if (api.getComponents() == null) api.setComponents(new Components());
            api.getComponents().addSecuritySchemes("adminBearer", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            if (api.getPaths() == null) return;
            api.getPaths().forEach((path, item) -> {
                if (!path.startsWith("/api/") || path.equals("/api/auth/login")) return;
                item.readOperationsMap().forEach((method, operation) -> {
                    if (method == PathItem.HttpMethod.POST || method == PathItem.HttpMethod.PUT ||
                        method == PathItem.HttpMethod.DELETE || method == PathItem.HttpMethod.PATCH) {
                        operation.addSecurityItem(new SecurityRequirement().addList("adminBearer"));
                    }
                });
            });
        };
    }
}
''')
files[Path('src/test/java/com/flightmanagement/api/security/ApiSecurityTest.java')]=r'''
package com.flightmanagement.api.security;

import com.flightmanagement.api.config.SecurityConfig;
import java.net.URI;
import java.net.http.*;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import static org.junit.jupiter.api.Assertions.*;

// These public test fixtures are not production credentials.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "server.address=127.0.0.1", "APP_ADMIN_USERNAME=test-admin",
    "APP_ADMIN_PASSWORD=test-only-password-12345",
    "APP_JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
    "APP_CORS_ORIGINS=http://localhost:5173,http://127.0.0.1:5173"
})
class ApiSecurityTest {
    @LocalServerPort int port;
    @Autowired JwtEncoder encoder;
    private final HttpClient client = HttpClient.newHttpClient();

    HttpResponse<String> request(String method, String path, String body, String token) throws Exception {
        var b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if (body != null) b.header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer "+token);
        return client.send(b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() :
                HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
    String login() throws Exception {
        var r = request("POST", "/api/auth/login",
                "{\"username\":\"test-admin\",\"password\":\"test-only-password-12345\"}", null);
        assertEquals(200, r.statusCode());
        var matcher = Pattern.compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"").matcher(r.body());
        assertTrue(matcher.find());
        return matcher.group(1);
    }
    String token(String scope, Instant issued, Instant expires, String audience) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).subject("test-admin")
                .audience(List.of(audience)).issuedAt(issued).expiresAt(expires)
                .claim("scope", scope).build())).getTokenValue();
    }
    @Test void publicReadsAndHealth() throws Exception {
        assertEquals(200, request("GET", "/api/airports", null, null).statusCode());
        assertEquals(200, request("GET", "/actuator/health", null, null).statusCode());
    }
    @Test void anonymousWritesDeniedAcrossAllEntities() throws Exception {
        for (String entity : List.of("airports", "airlines", "aircraft", "gates", "flights")) {
            assertEquals(401, request("POST", "/api/"+entity, "{}", null).statusCode());
            assertEquals(401, request("PUT", "/api/"+entity+"/1", "{}", null).statusCode());
            assertEquals(401, request("DELETE", "/api/"+entity+"/1", null, null).statusCode());
        }
    }
    @Test void invalidLoginDenied() throws Exception {
        assertEquals(401, request("POST", "/api/auth/login",
                "{\"username\":\"test-admin\",\"password\":\"wrong-password\"}", null).statusCode());
    }
    @Test void authenticatedWriteReachesBusinessValidation() throws Exception {
        // Invalid DTO proves authorization passed without modifying any data.
        assertEquals(400, request("POST", "/api/airports", "{}", login()).statusCode());
    }
    @Test void malformedTokenDenied() throws Exception {
        assertEquals(401, request("POST", "/api/airports", "{}", "invalid-token").statusCode());
    }
    @Test void expiredTokenDenied() throws Exception {
        Instant now = Instant.now();
        assertEquals(401, request("POST", "/api/airports", "{}",
                token("admin", now.minusSeconds(1200), now.minusSeconds(300), SecurityConfig.AUDIENCE)).statusCode());
    }
    @Test void wrongAudienceDenied() throws Exception {
        Instant now = Instant.now();
        assertEquals(401, request("POST", "/api/airports", "{}",
                token("admin", now, now.plusSeconds(900), "another-app")).statusCode());
    }
    @Test void insufficientScopeDenied() throws Exception {
        Instant now = Instant.now();
        assertEquals(403, request("POST", "/api/airports", "{}",
                token("read", now, now.plusSeconds(900), SecurityConfig.AUDIENCE)).statusCode());
    }
    @Test void bothDevelopmentCorsOriginsAllowed() throws Exception {
        for (String origin : List.of("http://localhost:5173", "http://127.0.0.1:5173")) {
            var r = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/airports"))
                    .header("Origin", origin).header("Access-Control-Request-Method", "POST")
                    .header("Access-Control-Request-Headers", "authorization,content-type")
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertTrue(r.statusCode() >= 200 && r.statusCode() < 300);
            assertEquals(origin, r.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
        }
    }
}
'''.strip()+'\n'
files[Path('docs/admin-authentication.md')]='''# Administrative API authentication

This is a single-administrator demonstration design, not a multi-user identity service.
Public GET endpoints remain unchanged. All other `/api/**` requests require a token with
scope `admin`, except login and CORS preflights. No HTTP Basic or cookie authentication.

## Backend-only environment variables

- `APP_ADMIN_USERNAME` (defaults to `admin`)
- `APP_ADMIN_PASSWORD` (unique, 16+ characters and at most 72 UTF-8 bytes)
- `APP_JWT_SECRET` (Base64 encoding of 32 cryptographically random bytes; generate with `openssl rand -base64 32`)
- `APP_CORS_ORIGINS` (existing comma-separated allowlist)

Do not commit secrets or place them in Vite environment variables. If both password and key
are absent, public reads work and admin login is disabled (503). Partial configuration fails startup.

## Contract for the frontend

POST `/api/auth/login` (relative to the server; `/auth/login` relative to the `/api` base URL)
with JSON `{"username":"admin","password":"<entered by administrator>"}`.

200 response: `{"accessToken":"<JWT>","tokenType":"Bearer","expiresIn":900}`.
The server checks signature, issuer, audience, expiry and admin scope. Keep the token in React
memory; clear it on logout, expiration or 401; do not put it in the URL or log it. Reload may
require login again. No refresh token. Send `Authorization: Bearer <accessToken>` on POST, PUT,
DELETE and other protected methods; never send credentials to a different API host.
401 = unauthenticated/invalid credentials or expired token; 403 = insufficient scope; 503 = login disabled.
Use the existing API error handling for business failures. Security filter errors may have no JSON body.
Swagger: execute login, copy accessToken, click Authorize, paste raw JWT.

## Existing scripts and tests

The old Postman collection and seeding scripts need bearer authentication for writes after this change.
For Postman set collection-level Bearer Token in a local variable (do not export the token) and rerun
against a local database. To seed, use the authenticated v3 script. Do not run Maven tests against AWS RDS.

## Before public release

Require HTTPS, login rate limiting at the reverse proxy/gateway, restricted RDS ingress,
external secret management and verified PR checks. Do not expose direct unencrypted backend ports.
This design has no server-side token revocation before expiry; rotate the signing key to invalidate all tokens.
'''
# Insert Maven dependency without reformatting the existing POM. Validate XML and ensure top-level dependency section.
pom=Path('pom.xml'); old=pom.read_text(); root=ET.fromstring(old)
ns={'m':'http://maven.apache.org/POM/4.0.0'}
deps=root.find('m:dependencies',ns)
if deps is None: raise SystemExit('No top-level Maven dependencies section; add dependency manually.')
artifacts={x.findtext('m:artifactId',namespaces=ns) for x in deps}
artifact='spring-boot-starter-security-oauth2-resource-server'
new=old
if artifact not in artifacts and 'spring-boot-starter-oauth2-resource-server' not in artifacts:
    matches=list(re.finditer(r'(?m)^([ \t]*)<dependencies>\s*$',old))
    # Generated Spring Initializr POM uses a single top-level dependencies section.
    if len(matches)!=1: raise SystemExit('Ambiguous Maven dependencies section; add '+artifact+' manually, then rerun.')
    m=matches[0]; insert=m.start()+len(m.group(1))
    # Insert directly after opening tag, preserve existing whitespace.
    end=old.index('>',insert)+1
    indent=m.group(1)+'    '
    new=old[:end]+'\n'+indent+'<dependency>\n'+indent+'    <groupId>org.springframework.boot</groupId>\n'+indent+'    <artifactId>'+artifact+'</artifactId>\n'+indent+'</dependency>'+old[end:]
    ET.fromstring(new)
# Confirm existing CORS explicitly allows Authorization. Do not silently replace custom code.
cors=base/'config/CorsConfig.java'
if not cors.exists() or '"Authorization"' not in cors.read_text():
    raise SystemExit('Review CorsConfig.java: allowedHeaders must include Authorization, Content-Type and Accept. No changes made.')
conflicts=[p for p,v in files.items() if p.exists() and p.read_text()!=v]
if conflicts: raise SystemExit('No changes made; conflicting files require review:\n'+'\n'.join(map(str,conflicts)))
for p,v in files.items():
    if p.exists(): print('UNCHANGED:',p); continue
    print('CREATE:',p)
    if not args.dry_run:
        p.parent.mkdir(parents=True,exist_ok=True);p.write_text(v)
if new!=old:
    print('UPDATE: pom.xml')
    if not args.dry_run: pom.write_text(new)
print('Security files ready. Run local Maven verify before building Docker.')
