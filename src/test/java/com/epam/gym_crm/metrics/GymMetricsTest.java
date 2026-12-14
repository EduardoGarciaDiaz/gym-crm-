package com.epam.gym_crm.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GymMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final GymMetrics metrics = new GymMetrics(registry);

    @Test
    void userRegistered_countsPerType() {
        metrics.userRegistered("trainee");
        metrics.userRegistered("trainee");
        metrics.userRegistered("trainer");

        assertThat(registry.counter(GymMetrics.USERS_REGISTERED, "type", "trainee").count()).isEqualTo(2.0);
        assertThat(registry.counter(GymMetrics.USERS_REGISTERED, "type", "trainer").count()).isEqualTo(1.0);
    }

    @Test
    void authAttempt_separatesSuccessAndFailureByRole() {
        metrics.authAttempt("trainee", true);
        metrics.authAttempt("trainee", false);
        metrics.authAttempt("trainee", false);
        metrics.authAttempt("trainer", true);

        assertThat(registry.counter(GymMetrics.AUTH_ATTEMPTS, "role", "trainee", "result", "success").count()).isEqualTo(1.0);
        assertThat(registry.counter(GymMetrics.AUTH_ATTEMPTS, "role", "trainee", "result", "failure").count()).isEqualTo(2.0);
        assertThat(registry.counter(GymMetrics.AUTH_ATTEMPTS, "role", "trainer", "result", "success").count()).isEqualTo(1.0);
    }

    @Test
    void trainingCreated_incrementsCounter() {
        metrics.trainingCreated();

        assertThat(registry.counter(GymMetrics.TRAININGS_CREATED).count()).isEqualTo(1.0);
    }

    @Test
    void noop_worksWithoutSpring() {
        GymMetrics standalone = GymMetrics.noop();

        standalone.trainingCreated();
        standalone.authAttempt("trainer", false);
    }
}
