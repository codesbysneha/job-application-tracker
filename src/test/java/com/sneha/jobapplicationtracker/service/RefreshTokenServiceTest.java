package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.entity.RefreshToken;
import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.exception.AuthenticationFailedException;
import com.sneha.jobapplicationtracker.repository.RefreshTokenRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    @Mock
    private RefreshTokenRepository repository;

    private RefreshTokenService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(
                repository, 14, Clock.fixed(NOW, ZoneOffset.UTC));

        user = new User("sneha@example.com", "hash");
        ReflectionTestUtils.setField(user, "id", 5L);
    }

    private RefreshToken storedToken(String raw, Instant expiresAt) {
        return new RefreshToken(
                user,
                RefreshTokenService.hash(raw),
                NOW.minusSeconds(60),
                expiresAt
        );
    }

    @Test
    void issueStoresOnlyAHashOfTheToken() {
        when(repository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String raw = service.issue(user);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());

        RefreshToken saved = captor.getValue();

        assertNotEquals(raw, saved.getTokenHash());
        assertEquals(RefreshTokenService.hash(raw), saved.getTokenHash());
        assertEquals(64, saved.getTokenHash().length());
        assertTrue(raw.length() >= 43);
        assertEquals(NOW.plus(Duration.ofDays(14)), saved.getExpiresAt());
        assertFalse(saved.isRevoked());
    }

    @Test
    void everyIssuedTokenIsDifferent() {
        when(repository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertNotEquals(service.issue(user), service.issue(user));
    }

    @Test
    void rotateUsesUpTheOldTokenAndIssuesANewOne() {
        RefreshToken existing = storedToken("old-token", NOW.plus(Duration.ofDays(1)));

        when(repository.findByTokenHash(RefreshTokenService.hash("old-token")))
                .thenReturn(Optional.of(existing));
        when(repository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.Rotation rotation = service.rotate("old-token");

        assertTrue(existing.isRevoked());
        assertEquals(user, rotation.user());
        assertNotEquals("old-token", rotation.refreshToken());
        assertFalse(rotation.refreshToken().isBlank());
    }

    @Test
    void rotateRejectsAnUnknownToken() {
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThrows(
                AuthenticationFailedException.class,
                () -> service.rotate("never-issued"));

        verify(repository, never()).save(any());
    }

    @Test
    void rotateRejectsAnExpiredToken() {
        RefreshToken expired = storedToken("expired-token", NOW.minusSeconds(1));

        when(repository.findByTokenHash(RefreshTokenService.hash("expired-token")))
                .thenReturn(Optional.of(expired));

        assertThrows(
                AuthenticationFailedException.class,
                () -> service.rotate("expired-token"));

        verify(repository, never()).save(any());
    }

    @Test
    void replayingAUsedTokenEndsEverySessionOfThatUser() {
        RefreshToken used = storedToken("used-token", NOW.plus(Duration.ofDays(1)));
        used.revoke(NOW.minusSeconds(60));

        when(repository.findByTokenHash(RefreshTokenService.hash("used-token")))
                .thenReturn(Optional.of(used));

        assertThrows(
                AuthenticationFailedException.class,
                () -> service.rotate("used-token"));

        verify(repository).revokeAllForUser(5L, NOW);
        verify(repository, never()).save(any());
    }

    @Test
    void aTokenUsedUpAFewSecondsAgoIsRejectedWithoutEndingEverySession() {
        RefreshToken justUsed = storedToken("just-used", NOW.plus(Duration.ofDays(1)));
        justUsed.revoke(NOW.minusSeconds(3));

        when(repository.findByTokenHash(RefreshTokenService.hash("just-used")))
                .thenReturn(Optional.of(justUsed));

        assertThrows(
                AuthenticationFailedException.class,
                () -> service.rotate("just-used"));

        verify(repository, never()).revokeAllForUser(any(), any());
    }

    @Test
    void blankOrMissingTokensAreRejectedWithoutTouchingTheDatabase() {
        assertThrows(AuthenticationFailedException.class, () -> service.rotate("   "));
        assertThrows(AuthenticationFailedException.class, () -> service.rotate(null));
        assertThrows(
                AuthenticationFailedException.class,
                () -> service.rotate("x".repeat(500)));

        verifyNoInteractions(repository);
    }

    @Test
    void revokeMarksTheTokenAsUsed() {
        RefreshToken token = storedToken("logout-token", NOW.plus(Duration.ofDays(1)));

        when(repository.findByTokenHash(RefreshTokenService.hash("logout-token")))
                .thenReturn(Optional.of(token));

        service.revoke("logout-token");

        assertTrue(token.isRevoked());
        assertEquals(NOW, token.getRevokedAt());
    }

    @Test
    void revokingAnUnknownTokenIsIgnored() {
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

        service.revoke("unknown");
        service.revoke(null);
    }

    @Test
    void theLifetimeMustBeSensible() {
        assertThrows(
                IllegalStateException.class,
                () -> new RefreshTokenService(repository, 0, Clock.systemUTC()));
        assertThrows(
                IllegalStateException.class,
                () -> new RefreshTokenService(repository, 365, Clock.systemUTC()));
    }
}
