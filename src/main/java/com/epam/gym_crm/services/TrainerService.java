package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.CreateUserResponseDTO;
import com.epam.gym_crm.dtos.TrainerDTO;
import com.epam.gym_crm.dtos.UpdateTrainerRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.exceptions.StateConflictException;
import com.epam.gym_crm.mappers.TrainerMapper;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
import com.epam.gym_crm.repositories.ITrainingTypeRepository;
import com.epam.gym_crm.repositories.IUserRepository;
import com.epam.gym_crm.utils.CredentialsGenerator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.epam.gym_crm.metrics.GymMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@Validated
@Transactional
public class TrainerService {

    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private ITrainerRepository trainerRepository;
    private ITraineeRepository traineeRepository;
    private IUserRepository userRepository;
    private ITrainingTypeRepository trainingTypeRepository;
    private CredentialsGenerator credentialsGenerator;
    private TrainerMapper trainerMapper;

    @Autowired
    public void setTrainerRepository(ITrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    private GymMetrics metrics = GymMetrics.noop();

    @Autowired
    public void setMetrics(GymMetrics metrics) {
        this.metrics = metrics;
    }

    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Autowired
    public void setTraineeRepository(ITraineeRepository traineeRepository) {
        this.traineeRepository = traineeRepository;
    }

    @Autowired
    public void setUserRepository(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Autowired
    public void setTrainingTypeRepository(ITrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
    }

    @Autowired
    public void setCredentialsGenerator(CredentialsGenerator credentialsGenerator) {
        this.credentialsGenerator = credentialsGenerator;
    }

    @Autowired
    public void setTrainerMapper(TrainerMapper trainerMapper) {
        this.trainerMapper = trainerMapper;
    }

    public CreateUserResponseDTO createTrainer(@NotNull @Valid TrainerDTO trainerDTO) {
        String firstName = trainerDTO.getFirstName();
        String lastName = trainerDTO.getLastName();
        String username = credentialsGenerator.generateUsername(firstName, lastName, userRepository::existsByUsername);
        TrainingType type = trainingTypeRepository.findByNameIgnoreCase(trainerDTO.getSpecialization())
                .orElseThrow(() -> new NoSuchElementException("Training type not found: " + trainerDTO.getSpecialization()));
        Trainer newTrainer = trainerMapper.dtoToTrainer(trainerDTO);

        newTrainer.setSpecialization(type);
        newTrainer.setUsername(username);
        String rawPassword = credentialsGenerator.generatePassword();
        newTrainer.setPassword(passwordEncoder.encode(rawPassword));
        newTrainer.setIsActive(true);

        newTrainer = trainerRepository.save(newTrainer);
        metrics.userRegistered("trainer");
        log.info("Trainer created with id={} and username={}", newTrainer.getId(), newTrainer.getUsername());
        return new CreateUserResponseDTO(newTrainer.getUsername(), rawPassword);
    }

    /** La especialización es de solo lectura: solo se actualizan nombre, apellido y estado. */
    public Trainer updateTrainer(@NotBlank String username, @NotNull @Valid UpdateTrainerRequest request) {
        log.info("Updating trainer {}", username);
        Trainer trainer = findOrThrow(username);

        trainerMapper.updateTrainerFromRequest(request, trainer);

        Trainer updated = trainerRepository.save(trainer);
        log.info("Trainer {} updated", username);
        return updated;
    }

    /** Trainees que tienen al menos un training con el trainer (lista de trainees del perfil). */
    @Transactional(readOnly = true)
    public List<Trainee> getTraineesOfTrainer(@NotBlank String username) {
        findOrThrow(username);
        return traineeRepository.findTraineesOfTrainer(username);
    }

    @Transactional(readOnly = true)
    public Optional<Trainer> getTrainerByUsername(String username) {
        log.debug("Looking up trainer with username={}", username);
        return trainerRepository.findByUsername(username);
    }

    public boolean changePassword(@NotBlank String username,
                                  @NotBlank String oldPassword,
                                  @NotBlank String newPassword) {
        Trainer trainer = findOrThrow(username);

        if (!passwordEncoder.matches(oldPassword, trainer.getPassword())) {
            log.warn("Password change rejected for trainer {}: wrong current password", username);
            return false;
        }

        trainer.setPassword(passwordEncoder.encode(newPassword));
        log.info("Password changed for trainer {}", username);
        return true;
    }

    /** PATCH de estado: no es idempotente, si ya está en el estado pedido se informa con un conflicto. */
    public void setActive(@NotBlank String username, boolean active) {
        Trainer trainer = findOrThrow(username);

        if (trainer.getIsActive() == active) {
            log.warn("Trainer {} is already {}", username, active ? "active" : "inactive");
            throw new StateConflictException("Trainer " + username + " is already " + (active ? "active" : "inactive"));
        }
        trainer.setIsActive(active);
        log.info("Trainer {} is now {}", username, active ? "active" : "inactive");
    }

    private Trainer findOrThrow(String username) {
        return trainerRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Trainer with username={} not found", username);
                    return new NoSuchElementException("Trainer not found: " + username);
                });
    }
}