package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.AuthResponse;
import com.sneha.jobapplicationtracker.dto.LoginRequest;
import com.sneha.jobapplicationtracker.dto.RegisterRequest;
import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.exception.AuthenticationFailedException;
import com.sneha.jobapplicationtracker.exception.BadRequestException;
import com.sneha.jobapplicationtracker.exception.ConflictException;
import com.sneha.jobapplicationtracker.repository.UserRepository;
import com.sneha.jobapplicationtracker.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    // Test-only secret. It is public, never use it anywhere real.
    private static final String SECRET = "rr8nt0HejAazQ1gSVP2hgpJXFeS284+xkbMjgA8/EARyZaRcL3vPbrmAMMS94ZUs";
    private static final String PASSWORD = "correct horse battery";

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenService refreshTokenService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository, encoder, new JwtService(SECRET, 60),
                refreshTokenService);

        lenient().when(refreshTokenService.issue(any(User.class)))
                .thenReturn("refresh-token-for-tests");
    }

    @Test
    void registerAndLoginReturnARefreshToken() {
        when(userRepository.existsByEmail("sneha@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 5L);
            return user;
        });
        when(userRepository.findByEmail("sneha@example.com"))
                .thenReturn(Optional.of(savedUser("sneha@example.com")));

        AuthResponse registered = authService.register(
                new RegisterRequest("sneha@example.com", PASSWORD));
        AuthResponse loggedIn = authService.login(
                new LoginRequest("sneha@example.com", PASSWORD));

        assertEquals("refresh-token-for-tests", registered.refreshToken());
        assertEquals("refresh-token-for-tests", loggedIn.refreshToken());
    }

    @Test
    void refreshReturnsNewTokensForTheSameUser() {
        User user = savedUser("sneha@example.com");

        when(refreshTokenService.rotate("old-refresh-token"))
                .thenReturn(new RefreshTokenService.Rotation(user, "new-refresh-token"));

        AuthResponse response = authService.refresh("old-refresh-token");

        assertEquals("new-refresh-token", response.refreshToken());
        assertEquals("sneha@example.com", response.email());
        assertFalse(response.token().isBlank());
    }

    @Test
    void refreshPassesARejectedTokenThrough() {
        when(refreshTokenService.rotate("bad"))
                .thenThrow(new AuthenticationFailedException("Your session has ended."));

        assertThrows(
                AuthenticationFailedException.class,
                () -> authService.refresh("bad"));
    }

    @Test
    void logoutRevokesTheRefreshToken() {
        authService.logout("some-refresh-token");

        verify(refreshTokenService).revoke("some-refresh-token");
    }

    private User savedUser(String email) {
        User user = new User(email, encoder.encode(PASSWORD));
        ReflectionTestUtils.setField(user, "id", 5L);
        return user;
    }

    @Test
    void registerStoresLowercaseEmailAndAHashedPassword() {
        when(userRepository.existsByEmail("sneha@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 5L);
            return user;
        });

        AuthResponse response = authService.register(
                new RegisterRequest("  Sneha@Example.COM ", PASSWORD));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());

        User stored = captor.getValue();
        assertEquals("sneha@example.com", stored.getEmail());
        assertNotEquals(PASSWORD, stored.getPasswordHash());
        assertTrue(encoder.matches(PASSWORD, stored.getPasswordHash()));

        assertEquals("sneha@example.com", response.email());
        assertEquals("Bearer", response.tokenType());
        assertFalse(response.token().isBlank());
        assertEquals(3600, response.expiresInSeconds());
    }

    @Test
    void registerRejectsADuplicateEmail() {
        when(userRepository.existsByEmail("sneha@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(
                new RegisterRequest("sneha@example.com", PASSWORD)));

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerTurnsADatabaseUniqueViolationIntoAConflict() {
        when(userRepository.existsByEmail("sneha@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(ConflictException.class, () -> authService.register(
                new RegisterRequest("sneha@example.com", PASSWORD)));
    }

    @Test
    void registerRejectsAPasswordLongerThan72Bytes() {
        // 40 characters, but 80 bytes, so it passes the length annotation.
        String longInBytes = "\u00e9".repeat(40);

        assertThrows(BadRequestException.class, () -> authService.register(
                new RegisterRequest("sneha@example.com", longInBytes)));

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void loginSucceedsWithTheCorrectPassword() {
        when(userRepository.findByEmail("sneha@example.com"))
                .thenReturn(Optional.of(savedUser("sneha@example.com")));

        AuthResponse response = authService.login(
                new LoginRequest("sneha@example.com", PASSWORD));

        assertEquals("sneha@example.com", response.email());
        assertFalse(response.token().isBlank());
    }

    @Test
    void loginNormalizesTheEmail() {
        when(userRepository.findByEmail("sneha@example.com"))
                .thenReturn(Optional.of(savedUser("sneha@example.com")));

        AuthResponse response = authService.login(
                new LoginRequest(" SNEHA@example.com ", PASSWORD));

        assertEquals("sneha@example.com", response.email());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameError() {
        when(userRepository.findByEmail("sneha@example.com"))
                .thenReturn(Optional.of(savedUser("sneha@example.com")));
        when(userRepository.findByEmail("nobody@example.com"))
                .thenReturn(Optional.empty());

        AuthenticationFailedException wrongPassword = assertThrows(
                AuthenticationFailedException.class,
                () -> authService.login(
                        new LoginRequest("sneha@example.com", "wrong password!!")));

        AuthenticationFailedException unknownEmail = assertThrows(
                AuthenticationFailedException.class,
                () -> authService.login(
                        new LoginRequest("nobody@example.com", PASSWORD)));

        assertEquals("Invalid email or password.", wrongPassword.getMessage());
        assertEquals(wrongPassword.getMessage(), unknownEmail.getMessage());
    }

    @Test
    void loginWithAnOverlongPasswordIsRejectedWithoutError() {
        when(userRepository.findByEmail("sneha@example.com"))
                .thenReturn(Optional.of(savedUser("sneha@example.com")));

        assertThrows(AuthenticationFailedException.class, () -> authService.login(
                new LoginRequest("sneha@example.com", "x".repeat(100))));
    }
}
