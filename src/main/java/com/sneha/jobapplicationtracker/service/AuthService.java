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

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    // BCrypt only reads the first 72 bytes of a password.
    private static final int MAX_PASSWORD_BYTES = 72;

    // The same message for a wrong email and a wrong password, so the
    // response does not reveal which accounts exist.
    private static final String INVALID_LOGIN = "Invalid email or password.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    // Used to spend the same time on unknown emails as on known ones.
    private final String dummyHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.dummyHash = passwordEncoder.encode("not-a-real-password-for-timing");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (tooLong(request.password())) {
            throw new BadRequestException(
                    "Password must be at most 72 bytes long."
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException(
                    "An account with this email already exists."
            );
        }

        User user = new User(email, passwordEncoder.encode(request.password()));

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            // Two people registering the same email at the same moment.
            throw new ConflictException(
                    "An account with this email already exists."
            );
        }

        return toResponse(user, refreshTokenService.issue(user));
    }

    // Not read-only: logging in stores a new refresh token.
    @Transactional
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());
        String password = request.password();

        User user = userRepository.findByEmail(email).orElse(null);

        // A password this long cannot be correct, and BCrypt must not be
        // given it.
        if (tooLong(password)) {
            throw new AuthenticationFailedException(INVALID_LOGIN);
        }

        String hashToCheck = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(password, hashToCheck);

        if (user == null || !matches) {
            throw new AuthenticationFailedException(INVALID_LOGIN);
        }

        return toResponse(user, refreshTokenService.issue(user));
    }

    // Trades a refresh token for a new access token and a new refresh token.
    // It must not roll back when it fails: a replayed token ends every
    // session, and that change has to be saved.
    @Transactional(noRollbackFor = AuthenticationFailedException.class)
    public AuthResponse refresh(String refreshToken) {
        RefreshTokenService.Rotation rotation =
                refreshTokenService.rotate(refreshToken);

        return toResponse(rotation.user(), rotation.refreshToken());
    }

    // Ends the session behind this refresh token.
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private AuthResponse toResponse(User user, String refreshToken) {
        return new AuthResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getEmail(),
                refreshToken
        );
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}
