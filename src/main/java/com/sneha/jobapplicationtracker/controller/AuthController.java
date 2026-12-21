package com.sneha.jobapplicationtracker.controller;

import com.sneha.jobapplicationtracker.dto.AuthResponse;
import com.sneha.jobapplicationtracker.dto.LoginRequest;
import com.sneha.jobapplicationtracker.dto.RefreshRequest;
import com.sneha.jobapplicationtracker.dto.RegisterRequest;
import com.sneha.jobapplicationtracker.exception.AuthenticationFailedException;
import com.sneha.jobapplicationtracker.security.AuthRateLimiter;
import com.sneha.jobapplicationtracker.security.AuthenticatedUser;
import com.sneha.jobapplicationtracker.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthRateLimiter rateLimiter;

    public AuthController(AuthService authService, AuthRateLimiter rateLimiter) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
    }

    // REGISTER
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest http) {

        rateLimiter.checkRequest(http.getRemoteAddr());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest http) {

        String ip = http.getRemoteAddr();

        rateLimiter.checkRequest(ip);
        rateLimiter.checkLoginAllowed(ip, request.email());

        try {
            AuthResponse response = authService.login(request);

            rateLimiter.clearLoginFailures(ip, request.email());

            return ResponseEntity.ok(response);
        } catch (AuthenticationFailedException exception) {
            rateLimiter.recordLoginFailure(ip, request.email());

            throw exception;
        }
    }

    // RENEW THE SESSION (the refresh token is single-use)
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshRequest request,
            HttpServletRequest http) {

        rateLimiter.checkRequest(http.getRemoteAddr());

        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    // LOG OUT (ends the session behind the refresh token)
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());

        return ResponseEntity.noContent().build();
    }

    // WHO AM I (needs a valid token)
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(
            @AuthenticationPrincipal AuthenticatedUser user) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", user.id());
        body.put("email", user.email());

        return ResponseEntity.ok(body);
    }
}
