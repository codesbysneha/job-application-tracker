package com.sneha.jobapplicationtracker.dto;

// What register, login and refresh return. It never contains the password
// or its hash. The refresh token is shown only here, once; the database keeps
// only its hash.
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        String email,
        String refreshToken
) {
}
