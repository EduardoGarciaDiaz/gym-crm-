package com.epam.gym_crm.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Métricas de negocio expuestas por Actuator (/actuator/metrics) y Prometheus (/actuator/prometheus).
 * <ul>
 *   <li>{@code gym.users.registered{type=trainee|trainer}}: perfiles creados.</li>
 *   <li>{@code gym.auth.attempts{role=...,result=success|failure}}: comprobaciones de usuario y contraseña.</li>
 *   <li>{@code gym.trainings.created}: trainings registrados.</li>
 * </ul>
 * Nunca se usa el username como etiqueta: sería una cardinalidad ilimitada.
 */
@Component
public class GymMetrics {

    static final String USERS_REGISTERED = "gym.users.registered";
    static final String AUTH_ATTEMPTS = "gym.auth.attempts";
    static final String TRAININGS_CREATED = "gym.trainings.created";

    private final MeterRegistry registry;

    public GymMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public static GymMetrics noop() {
        return new GymMetrics(new SimpleMeterRegistry());
    }

    public void userRegistered(String type) {
        registry.counter(USERS_REGISTERED, "type", type).increment();
    }

    public void authAttempt(String role, boolean success) {
        registry.counter(AUTH_ATTEMPTS, "role", role, "result", success ? "success" : "failure").increment();
    }

    public void trainingCreated() {
        registry.counter(TRAININGS_CREATED).increment();
    }
}
