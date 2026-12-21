package com.sneha.jobapplicationtracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Used to renew a session and to log out.
public record RefreshRequest(
        @NotBlank(message = "Refresh token is required.")
        @Size(max = 200, message = "Refresh token is invalid.")
        String refreshToken
) {
}
