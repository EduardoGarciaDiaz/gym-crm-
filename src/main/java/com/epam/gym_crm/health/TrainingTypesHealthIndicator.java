package com.epam.gym_crm.health;

import com.epam.gym_crm.repositories.ITrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("trainingTypes")
public class TrainingTypesHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(TrainingTypesHealthIndicator.class);

    private final ITrainingTypeRepository trainingTypeRepository;

    public TrainingTypesHealthIndicator(ITrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
    }

    @Override
    public Health health() {
        try {
            long count = trainingTypeRepository.count();
            if (count == 0) {
                log.error("Health check failed: the training_types table is empty");
                return Health.down().withDetail("reason", "No training types loaded").build();
            }
            return Health.up().withDetail("trainingTypes", count).build();
        } catch (Exception ex) {
            log.error("Health check failed while reading training types", ex);
            return Health.down().withDetail("error", ex.getClass().getSimpleName()).build();
        }
    }
}
