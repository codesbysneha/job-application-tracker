package com.sneha.jobapplicationtracker.security;

import com.sneha.jobapplicationtracker.exception.TooManyRequestsException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Slows down password guessing. It keeps two counts in memory:
//   1. Requests per IP address to login, register and refresh.
//   2. Failed logins per IP address and email together, so one person
//      guessing cannot lock the real owner out from another address.
// The counts reset when the app restarts, which is fine for a single
// instance. With several instances, move them to a shared store.
@Component
public class AuthRateLimiter {

    private static final Duration IP_WINDOW = Duration.ofMinutes(10);
    private static final Duration FAILURE_WINDOW = Duration.ofMinutes(15);

    // Keeps memory bounded if someone sends many different emails.
    private static final int SWEEP_THRESHOLD = 10_000;

    private final int ipMaxRequests;
    private final int maxLoginFailures;
    private final Clock clock;

    private final Map<String, Deque<Instant>> ipHits = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    @Autowired
    public AuthRateLimiter(
            @Value("${app.rate-limit.ip-max-requests:60}") int ipMaxRequests,
            @Value("${app.rate-limit.login-max-failures:5}") int maxLoginFailures) {
        this(ipMaxRequests, maxLoginFailures, Clock.systemUTC());
    }

    // Used by tests to control the clock.
    AuthRateLimiter(int ipMaxRequests, int maxLoginFailures, Clock clock) {
        if (ipMaxRequests < 1 || maxLoginFailures < 1) {
            throw new IllegalStateException(
                    "The rate limit settings must be at least 1."
            );
        }

        this.ipMaxRequests = ipMaxRequests;
        this.maxLoginFailures = maxLoginFailures;
        this.clock = clock;
    }

    // Counts one request from this IP, or throws when it is over the limit.
    public void checkRequest(String ip) {
        Instant now = clock.instant();
        Deque<Instant> hits = ipHits.computeIfAbsent(ip, key -> new ArrayDeque<>());

        synchronized (hits) {
            prune(hits, now, IP_WINDOW);

            if (hits.size() >= ipMaxRequests) {
                throw tooMany(hits.peekFirst(), IP_WINDOW, now);
            }

            hits.addLast(now);
        }

        sweep(ipHits, IP_WINDOW, now);
    }

    // Throws when this IP and email have failed too often recently.
    public void checkLoginAllowed(String ip, String email) {
        Instant now = clock.instant();
        Deque<Instant> recent = failures.get(key(ip, email));

        if (recent == null) {
            return;
        }

        synchronized (recent) {
            prune(recent, now, FAILURE_WINDOW);

            if (recent.size() >= maxLoginFailures) {
                throw tooMany(recent.peekFirst(), FAILURE_WINDOW, now);
            }
        }
    }

    public void recordLoginFailure(String ip, String email) {
        Instant now = clock.instant();
        Deque<Instant> recent =
                failures.computeIfAbsent(key(ip, email), k -> new ArrayDeque<>());

        synchronized (recent) {
            prune(recent, now, FAILURE_WINDOW);
            recent.addLast(now);
        }

        sweep(failures, FAILURE_WINDOW, now);
    }

    public void clearLoginFailures(String ip, String email) {
        failures.remove(key(ip, email));
    }

    private static String key(String ip, String email) {
        return ip + "|" + email.trim().toLowerCase(Locale.ROOT);
    }

    private static void prune(Deque<Instant> times, Instant now, Duration window) {
        Instant cutoff = now.minus(window);

        while (!times.isEmpty() && !times.peekFirst().isAfter(cutoff)) {
            times.pollFirst();
        }
    }

    private static void sweep(
            Map<String, Deque<Instant>> map,
            Duration window,
            Instant now
    ) {
        if (map.size() <= SWEEP_THRESHOLD) {
            return;
        }

        map.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                prune(entry.getValue(), now, window);

                return entry.getValue().isEmpty();
            }
        });
    }

    private static TooManyRequestsException tooMany(
            Instant oldest,
            Duration window,
            Instant now
    ) {
        long millis = Duration.between(now, oldest.plus(window)).toMillis();
        long seconds = Math.max(1, (millis + 999) / 1000);
        long minutes = (seconds + 59) / 60;

        return new TooManyRequestsException(
                "Too many attempts. Try again in " + minutes
                        + (minutes == 1 ? " minute." : " minutes."),
                seconds
        );
    }
}
