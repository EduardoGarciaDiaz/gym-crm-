package com.epam.gym_crm.facade;

import com.epam.gym_crm.dtos.*;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.services.AuthenticationService;
import com.epam.gym_crm.services.TraineeService;
import com.epam.gym_crm.services.TrainerService;
import com.epam.gym_crm.services.TrainingService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Punto de entrada único. Toda operación excepto registrar trainee/trainer, login y cambio de
 * contraseña exige credenciales. Reglas: leer = cualquier usuario autenticado con el rol indicado;
 * modificar o consultar listas propias = solo la propia cuenta.
 */
@Component
public class GymFacade {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final AuthenticationService authenticationService;

    public GymFacade(TraineeService traineeService,
                     TrainerService trainerService,
                     TrainingService trainingService,
                     AuthenticationService authenticationService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.authenticationService = authenticationService;
    }

    // ---- Autenticación (req. 3 y 4 del REST) ----

    public boolean matchTraineeCredentials(Credentials auth) {
        return authenticationService.matchesTrainee(auth);
    }

    public boolean matchTrainerCredentials(Credentials auth) {
        return authenticationService.matchesTrainer(auth);
    }

    /** Login: las credenciales deben corresponder a un trainee o a un trainer. */
    public void login(Credentials credentials) {
        if (!authenticationService.matchesTrainee(credentials) && !authenticationService.matchesTrainer(credentials)) {
            throw new AuthenticationException("Invalid username or password");
        }
    }

    /** Cambio de contraseña: la contraseña actual sirve de autenticación (trainee o trainer). */
    public void changePassword(String username, String oldPassword, String newPassword) {
        Credentials credentials = new Credentials(username, oldPassword);
        boolean changed;
        if (authenticationService.matchesTrainee(credentials)) {
            changed = traineeService.changePassword(username, oldPassword, newPassword);
        } else if (authenticationService.matchesTrainer(credentials)) {
            changed = trainerService.changePassword(username, oldPassword, newPassword);
        } else {
            throw new AuthenticationException("Invalid username or password");
        }
        if (!changed) {
            throw new AuthenticationException("Invalid username or password");
        }
    }

    // ---- Trainee ----

    public CreateUserResponseDTO createTrainee(TraineeDTO dto) {
        return traineeService.createTrainee(dto);
    }

    public Optional<Trainee> getTrainee(Credentials auth, String username) {
        authenticationService.authenticateTrainee(auth);
        return traineeService.getTraineeByUsername(username);
    }

    public List<Trainer> getTraineeTrainers(Credentials auth, String username) {
        authenticationService.authenticateTrainee(auth);
        return traineeService.getTrainersOfTrainee(username);
    }

    public Trainee updateTrainee(Credentials auth, String username, UpdateTraineeRequest request) {
        authenticationService.authenticateTrainee(auth);
        requireSelf(auth, username);
        return traineeService.updateTrainee(username, request);
    }

    public boolean deleteTrainee(Credentials auth, String username) {
        authenticationService.authenticateTrainee(auth);
        requireSelf(auth, username);
        return traineeService.deleteTraineeByUsername(username);
    }

    public void setTraineeActive(Credentials auth, String username, boolean active) {
        authenticationService.authenticateTrainee(auth);
        requireSelf(auth, username);
        traineeService.setActive(username, active);
    }

    public List<Trainer> getUnassignedTrainers(Credentials auth, String username) {
        authenticationService.authenticateTrainee(auth);
        requireSelf(auth, username);
        return traineeService.getUnassignedTrainers(username);
    }

    public List<Trainer> updateTraineeTrainers(Credentials auth, String username, List<String> trainerUsernames) {
        authenticationService.authenticateTrainee(auth);
        requireSelf(auth, username);
        return traineeService.updateTrainers(username, trainerUsernames);
    }

    public List<Training> getTraineeTrainings(Credentials auth, String username, TraineeTrainingCriteria criteria) {
        authenticationService.authenticateTrainee(auth);
        requireSelf(auth, username);
        return trainingService.getTraineeTrainings(username, criteria);
    }

    // ---- Trainer ----

    public CreateUserResponseDTO createTrainer(TrainerDTO dto) {
        return trainerService.createTrainer(dto);
    }

    public Optional<Trainer> getTrainer(Credentials auth, String username) {
        authenticationService.authenticateTrainer(auth);
        return trainerService.getTrainerByUsername(username);
    }

    public List<Trainee> getTrainerTrainees(Credentials auth, String username) {
        authenticationService.authenticateTrainer(auth);
        return trainerService.getTraineesOfTrainer(username);
    }

    public Trainer updateTrainer(Credentials auth, String username, UpdateTrainerRequest request) {
        authenticationService.authenticateTrainer(auth);
        requireSelf(auth, username);
        return trainerService.updateTrainer(username, request);
    }

    public void setTrainerActive(Credentials auth, String username, boolean active) {
        authenticationService.authenticateTrainer(auth);
        requireSelf(auth, username);
        trainerService.setActive(username, active);
    }

    public List<Training> getTrainerTrainings(Credentials auth, String username, TrainerTrainingCriteria criteria) {
        authenticationService.authenticateTrainer(auth);
        requireSelf(auth, username);
        return trainingService.getTrainerTrainings(username, criteria);
    }

    // ---- Training ----

    /** Solo el trainee o el trainer del training pueden crearlo. */
    public Training createTraining(Credentials auth, CreateTrainingRequest request) {
        authenticationService.authenticateUser(auth);
        if (!auth.username().equals(request.traineeUsername()) && !auth.username().equals(request.trainerUsername())) {
            throw new SecurityException("Only the trainee or the trainer of a training can create it");
        }
        return trainingService.createTraining(request);
    }

    public List<TrainingType> getTrainingTypes(Credentials auth) {
        authenticationService.authenticateUser(auth);
        return trainingService.getTrainingTypes();
    }

    private void requireSelf(Credentials auth, String targetUsername) {
        if (!auth.username().equals(targetUsername)) {
            throw new SecurityException("A user can only access or modify their own account");
        }
    }
}
