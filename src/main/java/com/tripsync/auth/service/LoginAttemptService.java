package com.tripsync.auth.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Very small in-memory brute-force protection for /auth/login.
 * Key = client IP + email. After MAX_FAILURES failed attempts inside WINDOW
 * the key is blocked until the window expires.
 * (For multiple app instances move this to Redis / a shared store.)
 */
@Service
public class LoginAttemptService {
    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempt(int failures, Instant windowStart) {}

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public String key(String ip, String email){
        String safeEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return (ip == null ? "unknown" : ip) + "|" + safeEmail;
    }

    public void checkAllowed(String key){
        Attempt attempt = attempts.get(key);
        if (attempt == null){
            return;
        }
        if (isExpired(attempt)){
            attempts.remove(key);
            return;
        }
        if (attempt.failures() >= MAX_FAILURES){
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed login attempts. Try again later.");
        }
    }

    public void recordFailure(String key){
        attempts.compute(key, (k, current) -> {
            if (current == null || isExpired(current)){
                return new Attempt(1, Instant.now());
            }
            return new Attempt(current.failures() + 1, current.windowStart());
        });
    }

    public void recordSuccess(String key){
        attempts.remove(key);
    }

    private boolean isExpired(Attempt attempt){
        return attempt.windowStart().plus(WINDOW).isBefore(Instant.now());
    }
}
