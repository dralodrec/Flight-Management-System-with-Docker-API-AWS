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
