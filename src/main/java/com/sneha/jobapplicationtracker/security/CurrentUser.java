package com.sneha.jobapplicationtracker.security;

import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.exception.AuthenticationFailedException;
import com.sneha.jobapplicationtracker.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// The logged-in user of the current request. Services use this to scope every
// query to the owner, so the user ID never comes from the request body.
@Component
public class CurrentUser {

    private final UserRepository userRepository;

    public CurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long id() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user.id();
        }

        throw new AuthenticationFailedException(
                "Authentication required. Please log in."
        );
    }

    // A reference to the user row, used as the owner of a new record.
    public User reference() {
        return userRepository.getReferenceById(id());
    }
}
