package com.epam.gym_crm.facade;

import com.epam.gym_crm.dtos.CreateTrainingRequest;
import com.epam.gym_crm.dtos.CreateUserResponseDTO;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.dtos.TraineeDTO;
import com.epam.gym_crm.dtos.TraineeTrainingCriteria;
import com.epam.gym_crm.dtos.TrainerDTO;
import com.epam.gym_crm.dtos.TrainerTrainingCriteria;
import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.dtos.UpdateTrainerRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.services.AuthenticationService;
import com.epam.gym_crm.services.TraineeService;
import com.epam.gym_crm.services.TrainerService;
import com.epam.gym_crm.services.TrainingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {

    private static final String INVALID = "Invalid username or password";

    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainerService trainerService;
    @Mock
    private TrainingService trainingService;
    @Mock
    private AuthenticationService authenticationService;

    private GymFacade facade;
    private final Credentials john = new Credentials("John.Smith", "pw");
    private final Credentials ana = new Credentials("Ana.Torres", "pw");

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService, authenticationService);
    }

    // ---- registro: sin credenciales ----

    @Test
    void createTrainee_needsNoAuthentication() {
        TraineeDTO dto = new TraineeDTO();
        CreateUserResponseDTO created = new CreateUserResponseDTO("John.Smith", "pw");
        when(traineeService.createTrainee(dto)).thenReturn(created);

        assertThat(facade.createTrainee(dto)).isSameAs(created);
        verifyNoInteractions(authenticationService);
    }

    @Test
    void createTrainer_needsNoAuthentication() {
        TrainerDTO dto = new TrainerDTO();
        CreateUserResponseDTO created = new CreateUserResponseDTO("Ana.Torres", "pw");
        when(trainerService.createTrainer(dto)).thenReturn(created);

        assertThat(facade.createTrainer(dto)).isSameAs(created);
        verifyNoInteractions(authenticationService);
    }

    // ---- match / login / cambio de contraseña ----

    @Test
    void matchTraineeCredentials_delegatesToAuthService() {
        when(authenticationService.matchesTrainee(john)).thenReturn(true);

        assertThat(facade.matchTraineeCredentials(john)).isTrue();
    }

    @Test
    void matchTrainerCredentials_delegatesToAuthService() {
        when(authenticationService.matchesTrainer(ana)).thenReturn(false);

        assertThat(facade.matchTrainerCredentials(ana)).isFalse();
    }

    @Test
    void login_validTrainee_doesNotThrow() {
        when(authenticationService.matchesTrainee(john)).thenReturn(true);

        facade.login(john);
    }

    @Test
    void login_validTrainer_doesNotThrow() {
        when(authenticationService.matchesTrainee(ana)).thenReturn(false);
        when(authenticationService.matchesTrainer(ana)).thenReturn(true);

        facade.login(ana);
    }

    @Test
    void login_invalidCredentials_throwsAuthenticationException() {
        assertThatThrownBy(() -> facade.login(john))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage(INVALID);
    }

    @Test
    void changePassword_trainee_changesTraineePassword() {
        when(authenticationService.matchesTrainee(new Credentials("John.Smith", "old"))).thenReturn(true);
        when(traineeService.changePassword("John.Smith", "old", "new")).thenReturn(true);

        facade.changePassword("John.Smith", "old", "new");

        verify(traineeService).changePassword("John.Smith", "old", "new");
        verifyNoInteractions(trainerService);
    }

    @Test
    void changePassword_trainer_changesTrainerPassword() {
        Credentials credentials = new Credentials("Ana.Torres", "old");
        when(authenticationService.matchesTrainee(credentials)).thenReturn(false);
        when(authenticationService.matchesTrainer(credentials)).thenReturn(true);
        when(trainerService.changePassword("Ana.Torres", "old", "new")).thenReturn(true);

        facade.changePassword("Ana.Torres", "old", "new");

        verify(trainerService).changePassword("Ana.Torres", "old", "new");
        verifyNoInteractions(traineeService);
    }

    @Test
    void changePassword_wrongOldPassword_throwsAndChangesNothing() {
        assertThatThrownBy(() -> facade.changePassword("John.Smith", "bad", "new"))
                .isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(traineeService, trainerService);
    }

    @Test
    void changePassword_serviceRefuses_throwsAuthenticationException() {
        when(authenticationService.matchesTrainee(new Credentials("John.Smith", "old"))).thenReturn(true);
        when(traineeService.changePassword("John.Smith", "old", "new")).thenReturn(false);

        assertThatThrownBy(() -> facade.changePassword("John.Smith", "old", "new"))
                .isInstanceOf(AuthenticationException.class);
    }

    // ---- trainee ----

    @Test
    void getTrainee_authenticatesThenDelegates() {
        Trainee t = new Trainee();
        when(traineeService.getTraineeByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThat(facade.getTrainee(john, "John.Smith")).containsSame(t);
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void getTrainee_badCredentials_throwsAndDoesNotTouchService() {
        doThrow(new AuthenticationException(INVALID)).when(authenticationService).authenticateTrainee(john);

        assertThatThrownBy(() -> facade.getTrainee(john, "John.Smith")).isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void getTraineeTrainers_authenticatesAsTraineeThenDelegates() {
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.getTrainersOfTrainee("John.Smith")).thenReturn(trainers);

        assertThat(facade.getTraineeTrainers(john, "John.Smith")).isSameAs(trainers);
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void updateTrainee_ownAccount_delegates() {
        UpdateTraineeRequest request = new UpdateTraineeRequest("John", "Smith", null, null, true);
        Trainee updated = new Trainee();
        when(traineeService.updateTrainee("John.Smith", request)).thenReturn(updated);

        assertThat(facade.updateTrainee(john, "John.Smith", request)).isSameAs(updated);
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void updateTrainee_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.updateTrainee(john, "Other.User",
                new UpdateTraineeRequest("A", "B", null, null, true)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void deleteTrainee_ownAccount_delegates() {
        when(traineeService.deleteTraineeByUsername("John.Smith")).thenReturn(true);

        assertThat(facade.deleteTrainee(john, "John.Smith")).isTrue();
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void deleteTrainee_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.deleteTrainee(john, "Other.User")).isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void setTraineeActive_ownAccount_delegates() {
        facade.setTraineeActive(john, "John.Smith", false);

        verify(authenticationService).authenticateTrainee(john);
        verify(traineeService).setActive("John.Smith", false);
    }

    @Test
    void setTraineeActive_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.setTraineeActive(john, "Other.User", true))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void getUnassignedTrainers_ownAccount_delegates() {
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.getUnassignedTrainers("John.Smith")).thenReturn(trainers);

        assertThat(facade.getUnassignedTrainers(john, "John.Smith")).isSameAs(trainers);
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void getUnassignedTrainers_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.getUnassignedTrainers(john, "Other.User"))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void updateTraineeTrainers_ownAccount_delegates() {
        List<String> usernames = List.of("Ana.Torres");
        List<Trainer> result = List.of(new Trainer());
        when(traineeService.updateTrainers("John.Smith", usernames)).thenReturn(result);

        assertThat(facade.updateTraineeTrainers(john, "John.Smith", usernames)).isSameAs(result);
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void updateTraineeTrainers_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.updateTraineeTrainers(john, "Other.User", List.of()))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void getTraineeTrainings_ownAccount_passesCriteria() {
        TraineeTrainingCriteria criteria = new TraineeTrainingCriteria(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "ana", "Yoga");
        List<Training> trainings = List.of(new Training());
        when(trainingService.getTraineeTrainings("John.Smith", criteria)).thenReturn(trainings);

        assertThat(facade.getTraineeTrainings(john, "John.Smith", criteria)).isSameAs(trainings);
        verify(authenticationService).authenticateTrainee(john);
    }

    @Test
    void getTraineeTrainings_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.getTraineeTrainings(john, "Other.User", TraineeTrainingCriteria.none()))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(trainingService);
    }

    @Test
    void getTraineeTrainings_badCredentials_neverReachesService() {
        doThrow(new AuthenticationException(INVALID)).when(authenticationService).authenticateTrainee(john);

        assertThatThrownBy(() -> facade.getTraineeTrainings(john, "John.Smith", TraineeTrainingCriteria.none()))
                .isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(trainingService);
    }

    // ---- trainer ----

    @Test
    void getTrainer_authenticatesAsTrainerThenDelegates() {
        Trainer t = new Trainer();
        when(trainerService.getTrainerByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        assertThat(facade.getTrainer(ana, "Ana.Torres")).containsSame(t);
        verify(authenticationService).authenticateTrainer(ana);
    }

    @Test
    void getTrainerTrainees_authenticatesAsTrainerThenDelegates() {
        List<Trainee> trainees = List.of(new Trainee());
        when(trainerService.getTraineesOfTrainer("Ana.Torres")).thenReturn(trainees);

        assertThat(facade.getTrainerTrainees(ana, "Ana.Torres")).isSameAs(trainees);
        verify(authenticationService).authenticateTrainer(ana);
    }

    @Test
    void updateTrainer_ownAccount_delegates() {
        UpdateTrainerRequest request = new UpdateTrainerRequest("Ana", "Torres", true);
        Trainer updated = new Trainer();
        when(trainerService.updateTrainer("Ana.Torres", request)).thenReturn(updated);

        assertThat(facade.updateTrainer(ana, "Ana.Torres", request)).isSameAs(updated);
        verify(authenticationService).authenticateTrainer(ana);
    }

    @Test
    void updateTrainer_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.updateTrainer(ana, "Other.User", new UpdateTrainerRequest("A", "B", true)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(trainerService);
    }

    @Test
    void setTrainerActive_ownAccount_delegates() {
        facade.setTrainerActive(ana, "Ana.Torres", true);

        verify(authenticationService).authenticateTrainer(ana);
        verify(trainerService).setActive("Ana.Torres", true);
    }

    @Test
    void setTrainerActive_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.setTrainerActive(ana, "Other.User", true))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(trainerService);
    }

    @Test
    void getTrainerTrainings_ownAccount_passesCriteria() {
        TrainerTrainingCriteria criteria = new TrainerTrainingCriteria(null, null, "john");
        List<Training> trainings = List.of(new Training());
        when(trainingService.getTrainerTrainings("Ana.Torres", criteria)).thenReturn(trainings);

        assertThat(facade.getTrainerTrainings(ana, "Ana.Torres", criteria)).isSameAs(trainings);
        verify(authenticationService).authenticateTrainer(ana);
    }

    @Test
    void getTrainerTrainings_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.getTrainerTrainings(ana, "Other.User", TrainerTrainingCriteria.none()))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(trainingService);
    }

    // ---- trainings y tipos ----

    @Test
    void createTraining_asTrainee_delegates() {
        CreateTrainingRequest request =
                new CreateTrainingRequest("John.Smith", "Ana.Torres", "Yoga", LocalDate.of(2026, 12, 1), 60);
        Training created = new Training();
        when(trainingService.createTraining(request)).thenReturn(created);

        assertThat(facade.createTraining(john, request)).isSameAs(created);
        verify(authenticationService).authenticateUser(john);
    }

    @Test
    void createTraining_asTrainer_delegates() {
        CreateTrainingRequest request =
                new CreateTrainingRequest("John.Smith", "Ana.Torres", "Yoga", LocalDate.of(2026, 12, 1), 60);
        Training created = new Training();
        when(trainingService.createTraining(request)).thenReturn(created);

        assertThat(facade.createTraining(ana, request)).isSameAs(created);
        verify(authenticationService).authenticateUser(ana);
    }

    @Test
    void createTraining_userWhoDoesNotParticipate_throwsSecurityException() {
        CreateTrainingRequest request =
                new CreateTrainingRequest("Other.Trainee", "Other.Trainer", "Yoga", LocalDate.of(2026, 12, 1), 60);

        assertThatThrownBy(() -> facade.createTraining(john, request)).isInstanceOf(SecurityException.class);
        verify(trainingService, never()).createTraining(request);
    }

    @Test
    void createTraining_badCredentials_neverReachesService() {
        doThrow(new AuthenticationException(INVALID)).when(authenticationService).authenticateUser(ana);

        assertThatThrownBy(() -> facade.createTraining(ana,
                new CreateTrainingRequest("John.Smith", "Ana.Torres", "Yoga", LocalDate.of(2026, 12, 1), 60)))
                .isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(trainingService);
    }

    @Test
    void getTrainingTypes_authenticatesAnyUserThenDelegates() {
        List<TrainingType> types = List.of(new TrainingType("Yoga"));
        when(trainingService.getTrainingTypes()).thenReturn(types);

        assertThat(facade.getTrainingTypes(john)).isSameAs(types);
        verify(authenticationService).authenticateUser(john);
    }

    @Test
    void getTrainingTypes_badCredentials_neverReachesService() {
        doThrow(new AuthenticationException(INVALID)).when(authenticationService).authenticateUser(john);

        assertThatThrownBy(() -> facade.getTrainingTypes(john)).isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(trainingService);
    }
}
