package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.CreateTrainingRequest;
import com.epam.gym_crm.dtos.TraineeTrainingCriteria;
import com.epam.gym_crm.dtos.TrainerTrainingCriteria;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
import com.epam.gym_crm.repositories.ITrainingRepository;
import com.epam.gym_crm.repositories.ITrainingTypeRepository;
import com.epam.gym_crm.repositories.TrainingSpecifications;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.epam.gym_crm.metrics.GymMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Validated
@Transactional
public class TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private ITrainingRepository trainingRepository;
    private ITraineeRepository traineeRepository;
    private ITrainerRepository trainerRepository;
    private ITrainingTypeRepository trainingTypeRepository;

    private GymMetrics metrics = GymMetrics.noop();

    @Autowired
    public void setMetrics(GymMetrics metrics) {
        this.metrics = metrics;
    }

    @Autowired
    public void setTrainingRepository(ITrainingRepository trainingRepository) {
        this.trainingRepository = trainingRepository;
    }

    @Autowired
    public void setTraineeRepository(ITraineeRepository traineeRepository) {
        this.traineeRepository = traineeRepository;
    }

    @Autowired
    public void setTrainerRepository(ITrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    @Autowired
    public void setTrainingTypeRepository(ITrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
    }

    /** El tipo de training es la especialización del trainer. */
    public Training createTraining(@NotNull @Valid CreateTrainingRequest request) {
        log.info("Creating training '{}' for trainee={} with trainer={}",
                request.trainingName(), request.traineeUsername(), request.trainerUsername());

        Trainee trainee = traineeRepository.findByUsername(request.traineeUsername())
                .orElseThrow(() -> new NoSuchElementException("Trainee not found: " + request.traineeUsername()));
        Trainer trainer = trainerRepository.findByUsername(request.trainerUsername())
                .orElseThrow(() -> new NoSuchElementException("Trainer not found: " + request.trainerUsername()));
        TrainingType type = trainer.getSpecialization();
        if (type == null) {
            throw new NoSuchElementException("Trainer " + request.trainerUsername() + " has no specialization");
        }

        Training newTraining = new Training();
        newTraining.setTrainee(trainee);
        newTraining.setTrainer(trainer);
        newTraining.setTrainingName(request.trainingName());
        newTraining.setTrainingType(type);
        newTraining.setTrainingDate(request.trainingDate());
        newTraining.setTrainingDuration(request.trainingDuration());

        newTraining = trainingRepository.save(newTraining);
        metrics.trainingCreated();
        log.info("Training created with id={}", newTraining.getId());
        return newTraining;
    }

    /** Req. 17: lista constante de tipos de training. */
    @Transactional(readOnly = true)
    public List<TrainingType> getTrainingTypes() {
        return trainingTypeRepository.findAll().stream()
                .sorted(Comparator.comparing(TrainingType::getId))
                .toList();
    }

    private static final Sort BY_DATE = Sort.by("trainingDate", "id");

    @Transactional(readOnly = true)
    public List<Training> getTraineeTrainings(@NotBlank String traineeUsername,
                                              @NotNull TraineeTrainingCriteria criteria) {
        if (!traineeRepository.existsByUsername(traineeUsername)) {
            throw new NoSuchElementException("Trainee not found: " + traineeUsername);
        }
        log.debug("Searching trainings of trainee {} with {}", traineeUsername, criteria);
        return trainingRepository.findAll(
                TrainingSpecifications.forTrainee(traineeUsername, criteria), BY_DATE);
    }

    @Transactional(readOnly = true)
    public List<Training> getTrainerTrainings(@NotBlank String trainerUsername,
                                              @NotNull TrainerTrainingCriteria criteria) {
        if (!trainerRepository.existsByUsername(trainerUsername)) {
            throw new NoSuchElementException("Trainer not found: " + trainerUsername);
        }
        log.debug("Searching trainings of trainer {} with {}", trainerUsername, criteria);
        return trainingRepository.findAll(
                TrainingSpecifications.forTrainer(trainerUsername, criteria), BY_DATE);
    }
}
