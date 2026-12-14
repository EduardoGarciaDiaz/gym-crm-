package com.epam.gym_crm.health;

import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
import com.epam.gym_crm.repositories.ITrainingRepository;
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
class UserRegistryHealthIndicatorTest {

    @Mock
    private ITraineeRepository traineeRepository;
    @Mock
    private ITrainerRepository trainerRepository;
    @Mock
    private ITrainingRepository trainingRepository;
    @InjectMocks
    private UserRegistryHealthIndicator indicator;

    @Test
    void tablesReadable_isUpWithCounts() {
        when(traineeRepository.count()).thenReturn(3L);
        when(trainerRepository.count()).thenReturn(2L);
        when(trainingRepository.count()).thenReturn(7L);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsEntry("trainees", 3L)
                .containsEntry("trainers", 2L)
                .containsEntry("trainings", 7L);
    }

    @Test
    void databaseError_isDown() {
        when(traineeRepository.count()).thenThrow(new IllegalStateException("connection refused"));

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("error", "IllegalStateException");
    }
}
