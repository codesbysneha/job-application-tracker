package com.sneha.jobapplicationtracker.security;

// The logged-in user, taken from a verified token.
public record AuthenticatedUser(Long id, String email) {
}
