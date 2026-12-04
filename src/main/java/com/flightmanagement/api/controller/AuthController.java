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
