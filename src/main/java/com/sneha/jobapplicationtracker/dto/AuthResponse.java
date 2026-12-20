package com.sneha.jobapplicationtracker.dto;

// What register and login return. It never contains the password or its hash.
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        String email
) {
}
