package com.sneha.jobapplicationtracker.security;

import com.sneha.jobapplicationtracker.exception.TooManyRequestsException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthRateLimiterTest {

    // A clock the test can move forward.
    private static final class MutableClock extends Clock {

        private Instant now = Instant.parse("2026-12-21T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private MutableClock clock;
    private AuthRateLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        limiter = new AuthRateLimiter(3, 5, clock);
    }

    @Test
    void anIpIsBlockedAfterTooManyRequests() {
        limiter.checkRequest("1.1.1.1");
        limiter.checkRequest("1.1.1.1");
        limiter.checkRequest("1.1.1.1");

        TooManyRequestsException exception = assertThrows(
                TooManyRequestsException.class,
                () -> limiter.checkRequest("1.1.1.1"));

        assertTrue(exception.getRetryAfterSeconds() > 0);
        assertTrue(exception.getMessage().contains("minute"));
    }

    @Test
    void theIpLimitResetsAfterTheWindow() {
        for (int i = 0; i < 3; i++) {
            limiter.checkRequest("1.1.1.1");
        }

        clock.advance(Duration.ofMinutes(11));

        assertDoesNotThrow(() -> limiter.checkRequest("1.1.1.1"));
    }

    @Test
    void anotherIpIsNotAffected() {
        for (int i = 0; i < 3; i++) {
            limiter.checkRequest("1.1.1.1");
        }

        assertDoesNotThrow(() -> limiter.checkRequest("2.2.2.2"));
    }

    @Test
    void loginIsBlockedAfterTooManyFailures() {
        for (int i = 0; i < 4; i++) {
            limiter.recordLoginFailure("1.1.1.1", "a@example.com");
        }

        assertDoesNotThrow(
                () -> limiter.checkLoginAllowed("1.1.1.1", "a@example.com"));

        limiter.recordLoginFailure("1.1.1.1", "a@example.com");

        assertThrows(
                TooManyRequestsException.class,
                () -> limiter.checkLoginAllowed("1.1.1.1", "a@example.com"));
    }

    @Test
    void aSuccessfulLoginClearsTheFailures() {
        for (int i = 0; i < 5; i++) {
            limiter.recordLoginFailure("1.1.1.1", "a@example.com");
        }

        limiter.clearLoginFailures("1.1.1.1", "a@example.com");

        assertDoesNotThrow(
                () -> limiter.checkLoginAllowed("1.1.1.1", "a@example.com"));
    }

    @Test
    void failuresExpireAfterTheWindow() {
        for (int i = 0; i < 5; i++) {
            limiter.recordLoginFailure("1.1.1.1", "a@example.com");
        }

        clock.advance(Duration.ofMinutes(16));

        assertDoesNotThrow(
                () -> limiter.checkLoginAllowed("1.1.1.1", "a@example.com"));
    }

    @Test
    void theEmailIsComparedWithoutCaseOrSpaces() {
        for (int i = 0; i < 5; i++) {
            limiter.recordLoginFailure("1.1.1.1", "A@Example.com");
        }

        assertThrows(
                TooManyRequestsException.class,
                () -> limiter.checkLoginAllowed("1.1.1.1", "  a@example.COM "));
    }

    @Test
    void failuresFromOneIpDoNotLockOutTheSameEmailElsewhere() {
        for (int i = 0; i < 5; i++) {
            limiter.recordLoginFailure("1.1.1.1", "a@example.com");
        }

        assertDoesNotThrow(
                () -> limiter.checkLoginAllowed("9.9.9.9", "a@example.com"));
    }

    @Test
    void theSettingsMustBeAtLeastOne() {
        assertThrows(
                IllegalStateException.class,
                () -> new AuthRateLimiter(0, 5, clock));
        assertThrows(
                IllegalStateException.class,
                () -> new AuthRateLimiter(5, 0, clock));
    }
}
