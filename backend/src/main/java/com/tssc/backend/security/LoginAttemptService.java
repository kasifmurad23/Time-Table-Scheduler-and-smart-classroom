package com.tssc.backend.security;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Attempts state = attempts.get(key);
        if (state == null) return false;
        synchronized (state) {
            if (state.blockedUntil != null && state.blockedUntil.isAfter(Instant.now())) return true;
            if (state.blockedUntil != null || state.firstFailure.plus(WINDOW).isBefore(Instant.now())) {
                attempts.remove(key, state);
                return false;
            }
            return false;
        }
    }

    public void recordFailure(String key) {
        Instant now = Instant.now();
        Attempts state = attempts.compute(key, (ignored, current) -> {
            if (current == null || current.firstFailure.plus(WINDOW).isBefore(now))
                return new Attempts(now);
            return current;
        });
        synchronized (state) {
            state.failures++;
            if (state.failures >= MAX_FAILURES) state.blockedUntil = now.plus(WINDOW);
        }
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private static final class Attempts {
        private final Instant firstFailure;
        private int failures;
        private Instant blockedUntil;

        private Attempts(Instant firstFailure) {
            this.firstFailure = firstFailure;
        }
    }
}
