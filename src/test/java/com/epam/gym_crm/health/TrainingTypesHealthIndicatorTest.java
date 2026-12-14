package com.epam.gym_crm.health;

import com.epam.gym_crm.repositories.ITrainingTypeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypesHealthIndicatorTest {

    @Mock
    private ITrainingTypeRepository repository;
    @InjectMocks
    private TrainingTypesHealthIndicator indicator;

    @Test
    void typesLoaded_isUpWithCount() {
        when(repository.count()).thenReturn(5L);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("trainingTypes", 5L);
    }

    @Test
    void emptyTable_isDown() {
        when(repository.count()).thenReturn(0L);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("reason");
    }

    @Test
    void databaseError_isDownWithoutLeakingMessage() {
        when(repository.count()).thenThrow(new IllegalStateException("password=secret"));

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails().toString()).doesNotContain("secret");
        assertThat(health.getDetails()).containsEntry("error", "IllegalStateException");
    }
}
