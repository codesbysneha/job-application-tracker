
package com.sneha.jobapplicationtracker.support;

import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.repository.UserRepository;
import com.sneha.jobapplicationtracker.security.AuthenticatedUser;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

// Helpers for tests that call services directly, without an HTTP request.
public final class TestSecurity {

    private TestSecurity() {
    }

    // Saves a user with a unique email (the password hash is a placeholder).
    public static User createUser(UserRepository userRepository, String label) {
        return userRepository.saveAndFlush(new User(
                label + "-" + UUID.randomUUID() + "@test.local",
                "not-a-real-hash"
        ));
    }

    // Makes this user the logged-in user for the current thread.
    public static void loginAs(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(user.getId(), user.getEmail()),
                        null,
                        List.of()
                )
        );
    }

    public static void logout() {
        SecurityContextHolder.clearContext();
    }
}
