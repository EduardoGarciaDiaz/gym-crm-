package com.epam.gym_crm.health;

import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
import com.epam.gym_crm.repositories.ITrainingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("userRegistry")
public class UserRegistryHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(UserRegistryHealthIndicator.class);

    private final ITraineeRepository traineeRepository;
    private final ITrainerRepository trainerRepository;
    private final ITrainingRepository trainingRepository;

    public UserRegistryHealthIndicator(ITraineeRepository traineeRepository,
                                       ITrainerRepository trainerRepository,
                                       ITrainingRepository trainingRepository) {
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
    }

    @Override
    public Health health() {
        try {
            return Health.up()
                    .withDetail("trainees", traineeRepository.count())
                    .withDetail("trainers", trainerRepository.count())
                    .withDetail("trainings", trainingRepository.count())
                    .build();
        } catch (Exception ex) {
            log.error("Health check failed while counting users and trainings", ex);
            return Health.down().withDetail("error", ex.getClass().getSimpleName()).build();
        }
    }
}
