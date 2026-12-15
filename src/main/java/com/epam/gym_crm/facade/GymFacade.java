package com.epam.gym_crm.facade;

import com.epam.gym_crm.dtos.*;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.security.Role;
import com.epam.gym_crm.services.AuthenticationService;
import com.epam.gym_crm.services.TraineeService;
import com.epam.gym_crm.services.TrainerService;
import com.epam.gym_crm.services.TrainingService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Punto de entrada único. Toda operación excepto registrar trainee/trainer, login y cambio de
 * contraseña exige un usuario autenticado con JWT (Spring Security ya validó el token). Reglas: leer = cualquier usuario autenticado con el rol indicado;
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

    // ---- Autenticación (login, logout y cambio de contraseña) ----

    /** Login: comprueba usuario y contraseña (con protección contra fuerza bruta) y devuelve un JWT. */
    public TokenResponse login(Credentials credentials) {
        return authenticationService.login(credentials);
    }

    /** Cambio de contraseña: la contraseña actual sirve de autenticación (cuenta como intento de login). */
    public void changePassword(String username, String oldPassword, String newPassword) {
        Role role = authenticationService.verify(new Credentials(username, oldPassword));
        boolean changed = role == Role.TRAINEE
                ? traineeService.changePassword(username, oldPassword, newPassword)
                : trainerService.changePassword(username, oldPassword, newPassword);
        if (!changed) {
            throw new AuthenticationException("Invalid username or password");
        }
    }

    // ---- Trainee ----

    public RegistrationResponse createTrainee(TraineeDTO dto) {
        CreateUserResponseDTO created = traineeService.createTrainee(dto);
        return RegistrationResponse.of(created, authenticationService.issueToken(created.username(), Role.TRAINEE));
    }

    public Optional<Trainee> getTrainee(CurrentUser auth, String username) {
        auth.requireTrainee();
        return traineeService.getTraineeByUsername(username);
    }

    public List<Trainer> getTraineeTrainers(CurrentUser auth, String username) {
        auth.requireTrainee();
        return traineeService.getTrainersOfTrainee(username);
    }

    public Trainee updateTrainee(CurrentUser auth, String username, UpdateTraineeRequest request) {
        auth.requireTrainee();
        requireSelf(auth, username);
        return traineeService.updateTrainee(username, request);
    }

    public boolean deleteTrainee(CurrentUser auth, String username) {
        auth.requireTrainee();
        requireSelf(auth, username);
        return traineeService.deleteTraineeByUsername(username);
    }

    public void setTraineeActive(CurrentUser auth, String username, boolean active) {
        auth.requireTrainee();
        requireSelf(auth, username);
        traineeService.setActive(username, active);
    }

    public List<Trainer> getUnassignedTrainers(CurrentUser auth, String username) {
        auth.requireTrainee();
        requireSelf(auth, username);
        return traineeService.getUnassignedTrainers(username);
    }

    public List<Trainer> updateTraineeTrainers(CurrentUser auth, String username, List<String> trainerUsernames) {
        auth.requireTrainee();
        requireSelf(auth, username);
        return traineeService.updateTrainers(username, trainerUsernames);
    }

    public List<Training> getTraineeTrainings(CurrentUser auth, String username, TraineeTrainingCriteria criteria) {
        auth.requireTrainee();
        requireSelf(auth, username);
        return trainingService.getTraineeTrainings(username, criteria);
    }

    // ---- Trainer ----

    public RegistrationResponse createTrainer(TrainerDTO dto) {
        CreateUserResponseDTO created = trainerService.createTrainer(dto);
        return RegistrationResponse.of(created, authenticationService.issueToken(created.username(), Role.TRAINER));
    }

    public Optional<Trainer> getTrainer(CurrentUser auth, String username) {
        auth.requireTrainer();
        return trainerService.getTrainerByUsername(username);
    }

    public List<Trainee> getTrainerTrainees(CurrentUser auth, String username) {
        auth.requireTrainer();
        return trainerService.getTraineesOfTrainer(username);
    }

    public Trainer updateTrainer(CurrentUser auth, String username, UpdateTrainerRequest request) {
        auth.requireTrainer();
        requireSelf(auth, username);
        return trainerService.updateTrainer(username, request);
    }

    public void setTrainerActive(CurrentUser auth, String username, boolean active) {
        auth.requireTrainer();
        requireSelf(auth, username);
        trainerService.setActive(username, active);
    }

    public List<Training> getTrainerTrainings(CurrentUser auth, String username, TrainerTrainingCriteria criteria) {
        auth.requireTrainer();
        requireSelf(auth, username);
        return trainingService.getTrainerTrainings(username, criteria);
    }

    // ---- Training ----

    /** Solo el trainee o el trainer del training pueden crearlo. */
    public Training createTraining(CurrentUser auth, CreateTrainingRequest request) {
        if (!auth.username().equals(request.traineeUsername()) && !auth.username().equals(request.trainerUsername())) {
            throw new SecurityException("Only the trainee or the trainer of a training can create it");
        }
        return trainingService.createTraining(request);
    }

    public List<TrainingType> getTrainingTypes(CurrentUser auth) {
        return trainingService.getTrainingTypes();
    }

    private void requireSelf(CurrentUser auth, String targetUsername) {
        if (!auth.username().equals(targetUsername)) {
            throw new SecurityException("A user can only access or modify their own account");
        }
    }
}
