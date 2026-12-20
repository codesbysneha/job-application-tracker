package com.sneha.jobapplicationtracker.security;

import com.sneha.jobapplicationtracker.entity.User;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    // Test-only secrets. They are public, never use them anywhere real.
    private static final String SECRET = "rr8nt0HejAazQ1gSVP2hgpJXFeS284+xkbMjgA8/EARyZaRcL3vPbrmAMMS94ZUs";
    private static final String OTHER_SECRET = "EIudqLJGuGcDO6Z20C5kEItSSFXOfmblFK7gqSasv2PW7AWKpPeDocxLNCPvFdsn";

    private final JwtService jwtService = new JwtService(SECRET, 60);

    private User userWithId(long id) {
        User user = new User("sneha@example.com", "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void validTokenReturnsTheUserId() {
        String token = jwtService.generateToken(userWithId(7L));

        assertEquals(Optional.of(7L), jwtService.validateAndGetUserId(token));
    }

    @Test
    void expirationIsReportedInSeconds() {
        assertEquals(3600, jwtService.getExpirationSeconds());
    }

    @Test
    void expiredTokenIsRejected() {
        Clock twoHoursAgo = Clock.fixed(
                Instant.now().minus(2, ChronoUnit.HOURS), ZoneOffset.UTC);

        String token = new JwtService(SECRET, 60, twoHoursAgo)
                .generateToken(userWithId(7L));

        assertTrue(jwtService.validateAndGetUserId(token).isEmpty());
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtService(OTHER_SECRET, 60)
                .generateToken(userWithId(7L));

        assertTrue(jwtService.validateAndGetUserId(token).isEmpty());
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken(userWithId(7L));
        String[] parts = token.split("\\.");

        // Swap in a payload for a different user but keep the old signature.
        String forgedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                new String(Base64.getUrlDecoder().decode(parts[1]))
                        .replace("\"7\"", "\"8\"").getBytes());

        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        assertTrue(jwtService.validateAndGetUserId(forged).isEmpty());
    }

    @Test
    void garbageAndEmptyTokensAreRejected() {
        assertTrue(jwtService.validateAndGetUserId("not.a.token").isEmpty());
        assertTrue(jwtService.validateAndGetUserId("").isEmpty());
        assertTrue(jwtService.validateAndGetUserId("   ").isEmpty());
        assertTrue(jwtService.validateAndGetUserId(null).isEmpty());
    }

    @Test
    void secretThatIsTooShortIsRejected() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(IllegalStateException.class,
                () -> new JwtService(shortSecret, 60));
    }

    @Test
    void secretThatIsNotRandomIsRejected() {
        // 48 bytes that are all zero: long enough, but not random.
        String zeros = Base64.getEncoder().encodeToString(new byte[48]);

        assertThrows(IllegalStateException.class,
                () -> new JwtService(zeros, 60));
    }

    @Test
    void placeholderBlankAndNonBase64SecretsAreRejected() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("changeme-changeme-changeme-changeme", 60));
        assertThrows(IllegalStateException.class,
                () -> new JwtService("   ", 60));
        assertThrows(IllegalStateException.class,
                () -> new JwtService("***not base64***", 60));
    }

    @Test
    void invalidLifetimeIsRejected() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService(SECRET, 0));
        assertThrows(IllegalStateException.class,
                () -> new JwtService(SECRET, 5000));
    }
}
