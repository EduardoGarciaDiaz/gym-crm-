package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.TraineeDTO;
import com.epam.gym_crm.dtos.CreateUserResponseDTO;
import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.exceptions.StateConflictException;
import com.epam.gym_crm.mappers.TraineeMapper;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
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

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

@Service
@Validated
@Transactional
public class TraineeService {

    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private ITraineeRepository traineeRepository;
    private ITrainerRepository trainerRepository;
    private IUserRepository userRepository;
    private CredentialsGenerator credentialsGenerator;
    private TraineeMapper traineeMapper;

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
    public void setTrainerRepository(ITrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    @Autowired
    public void setUserRepository(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Autowired
    public void setCredentialsGenerator(CredentialsGenerator credentialsGenerator) {
        this.credentialsGenerator = credentialsGenerator;
    }

    @Autowired
    public void setTraineeMapper(TraineeMapper traineeMapper) {
        this.traineeMapper = traineeMapper;
    }

    public CreateUserResponseDTO createTrainee(@NotNull @Valid TraineeDTO traineeDTO) {
        String firstName = traineeDTO.getFirstName();
        String lastName = traineeDTO.getLastName();
        String username = credentialsGenerator.generateUsername(
                firstName,
                lastName,
                userRepository::existsByUsername
        );

        Trainee newTrainee = traineeMapper.dtoToTrainee(traineeDTO);
        newTrainee.setUsername(username);
        String rawPassword = credentialsGenerator.generatePassword();
        newTrainee.setPassword(passwordEncoder.encode(rawPassword));
        newTrainee.setIsActive(true);

        newTrainee = traineeRepository.save(newTrainee);
        metrics.userRegistered("trainee");
        log.info("Trainee created with id={} and username={}", newTrainee.getId(), newTrainee.getUsername());
        return new CreateUserResponseDTO(newTrainee.getUsername(), rawPassword);
    }


    public boolean deleteTraineeByUsername(String username) {
        log.info("Deleting trainee with username={}", username);
        long deleted = traineeRepository.deleteByUsername(username);

        if (deleted > 0) {
            log.info("Trainee with username={} deleted along with their trainings", username);
            return true;
        }
        log.warn("Trainee with username={} not found, nothing deleted", username);
        return false;
    }

    public Trainee updateTrainee(@NotBlank String username, @NotNull @Valid UpdateTraineeRequest request) {
        log.info("Updating trainee {}", username);

        Trainee trainee = findOrThrow(username);

        traineeMapper.updateTraineeFromRequest(request, trainee);

        Trainee updated = traineeRepository.save(trainee);
        log.info("Trainee {} updated", username);
        return updated;
    }

    @Transactional(readOnly = true)
    public Optional<Trainee> getTraineeByUsername(String username) {
        log.debug("Looking up trainee with username={}", username);
        return traineeRepository.findByUsername(username);
    }

    public boolean changePassword(@NotBlank String username,
                                  @NotBlank String oldPassword,
                                  @NotBlank String newPassword) {
        Trainee trainee = findOrThrow(username);

        if (!passwordEncoder.matches(oldPassword, trainee.getPassword())) {
            log.warn("Password change rejected for trainee {}: wrong current password", username);
            return false;
        }

        trainee.setPassword(passwordEncoder.encode(newPassword));
        log.info("Password changed for trainee {}", username);
        return true;
    }

    /** PATCH de estado: no es idempotente, si ya está en el estado pedido se informa con un conflicto. */
    public void setActive(@NotBlank String username, boolean active) {
        Trainee trainee = findOrThrow(username);

        if (trainee.getIsActive() == active) {
            log.warn("Trainee {} is already {}", username, active ? "active" : "inactive");
            throw new StateConflictException("Trainee " + username + " is already " + (active ? "active" : "inactive"));
        }
        trainee.setIsActive(active);
        log.info("Trainee {} is now {}", username, active ? "active" : "inactive");
    }

    /** Reemplaza la lista de trainers asignados al trainee por la indicada (puede quedar vacía). */
    public List<Trainer> updateTrainers(@NotBlank String username, @NotNull List<@NotBlank String> trainerUsernames) {
        Trainee trainee = findOrThrow(username);

        Set<String> requested = new HashSet<>(trainerUsernames);
        List<Trainer> found = requested.isEmpty() ? List.of() : trainerRepository.findByUsernameIn(requested);

        Set<String> missing = new TreeSet<>(requested);
        found.forEach(t -> missing.remove(t.getUsername()));
        if (!missing.isEmpty()) {
            log.warn("Cannot update trainers of {}: unknown trainers {}", username, missing);
            throw new NoSuchElementException("Trainers not found: " + missing);
        }

        trainee.setTrainers(new HashSet<>(found));
        log.info("Trainee {} now has {} assigned trainers", username, found.size());
        return found.stream().sorted(Comparator.comparing(Trainer::getUsername)).toList();
    }

    @Transactional(readOnly = true)
    public List<Trainer> getTrainersOfTrainee(@NotBlank String username) {
        findOrThrow(username);
        return trainerRepository.findTrainersOfTrainee(username);
    }

    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(@NotBlank String username) {
        findOrThrow(username);
        List<Trainer> trainers = trainerRepository.findActiveNotAssignedToTrainee(username);
        log.debug("Trainee {} has {} unassigned active trainers", username, trainers.size());
        return trainers;
    }

    private Trainee findOrThrow(String username) {
        return traineeRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Trainee with username={} not found", username);
                    return new NoSuchElementException("Trainee not found: " + username);
                });
    }
}