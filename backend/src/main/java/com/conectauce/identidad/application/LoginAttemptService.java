package com.conectauce.identidad.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Freno básico contra fuerza bruta, por correo y en memoria. Se reinicia con la aplicación
 * y no se comparte entre instancias.
 */
@Service
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Attempts(int failures, Instant expiresAt) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public boolean isBlocked(String email) {
        Attempts current = attempts.get(email);
        return current != null
                && current.failures() >= MAX_FAILURES
                && current.expiresAt().isAfter(clock.instant());
    }

    public void recordFailure(String email) {
        Instant now = clock.instant();
        if (attempts.size() >= CLEANUP_THRESHOLD) {
            attempts.values().removeIf(value -> !value.expiresAt().isAfter(now));
        }
        attempts.compute(email, (key, current) -> {
            int previous = current == null || !current.expiresAt().isAfter(now) ? 0 : current.failures();
            return new Attempts(previous + 1, now.plus(WINDOW));
        });
    }

    public void reset(String email) {
        attempts.remove(email);
    }
}
