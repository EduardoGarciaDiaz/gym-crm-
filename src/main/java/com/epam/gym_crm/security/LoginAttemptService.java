package com.epam.gym_crm.security;

import com.epam.gym_crm.exceptions.AccountLockedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protección contra fuerza bruta: tras {@code max-attempts} contraseñas incorrectas seguidas
 * el username queda bloqueado {@code lock-minutes} minutos (por defecto 3 intentos y 5 minutos).
 * <p>
 * Se cuenta por username aunque no exista, así un atacante no puede distinguir usuarios reales
 * de inventados. Los datos viven en memoria: se pierden al reiniciar y no se comparten entre
 * varias instancias de la aplicación (en ese caso habría que moverlos a Redis o a la base de datos).
 */
@Component
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);
    private static final int PURGE_THRESHOLD = 10_000;

    private record State(int failures, Instant lastFailure, Instant lockedUntil) {
    }

    private final Map<String, State> states = new ConcurrentHashMap<>();
    private final Clock clock;
    private final int maxAttempts;
    private final Duration lockDuration;

    public LoginAttemptService(Clock clock,
                               @Value("${app.security.brute-force.max-attempts:3}") int maxAttempts,
                               @Value("${app.security.brute-force.lock-minutes:5}") long lockMinutes) {
        this.clock = clock;
        this.maxAttempts = maxAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    /** Lanza {@link AccountLockedException} si el username sigue bloqueado. */
    public void checkNotBlocked(String username) {
        Instant now = clock.instant();
        State state = states.get(username);
        if (state == null || state.lockedUntil() == null) {
            return;
        }
        if (now.isBefore(state.lockedUntil())) {
            long remaining = Math.max(1, Duration.between(now, state.lockedUntil()).toSeconds());
            log.warn("Login blocked for username={}: {} seconds remaining", username, remaining);
            throw new AccountLockedException(remaining);
        }
        states.remove(username, state);
    }

    public void recordFailure(String username) {
        Instant now = clock.instant();
        states.compute(username, (key, previous) -> {
            int failures = 1;
            if (previous != null && !isStale(previous, now)) {
                failures = previous.failures() + 1;
            }
            Instant lockedUntil = failures >= maxAttempts ? now.plus(lockDuration) : null;
            if (lockedUntil != null) {
                log.warn("Username={} blocked until {} after {} failed logins", username, lockedUntil, failures);
            }
            return new State(failures, now, lockedUntil);
        });
        if (states.size() > PURGE_THRESHOLD) {
            purge(now);
        }
    }

    public void recordSuccess(String username) {
        states.remove(username);
    }

    /** Un contador de fallos viejo (sin bloqueo) empieza de cero. */
    private boolean isStale(State state, Instant now) {
        if (state.lockedUntil() != null) {
            return !now.isBefore(state.lockedUntil());
        }
        return state.lastFailure().plus(lockDuration).isBefore(now);
    }

    private void purge(Instant now) {
        states.entrySet().removeIf(entry -> isStale(entry.getValue(), now));
    }
}
