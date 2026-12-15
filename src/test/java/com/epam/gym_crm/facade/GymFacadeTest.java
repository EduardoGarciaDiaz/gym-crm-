package com.epam.gym_crm.facade;

import com.epam.gym_crm.dtos.CreateTrainingRequest;
import com.epam.gym_crm.dtos.CreateUserResponseDTO;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.dtos.RegistrationResponse;
import com.epam.gym_crm.dtos.TokenResponse;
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
import com.epam.gym_crm.exceptions.AccountLockedException;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.security.Role;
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
import static org.mockito.ArgumentMatchers.any;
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
    private final CurrentUser john = new CurrentUser("John.Smith", Role.TRAINEE);
    private final CurrentUser ana = new CurrentUser("Ana.Torres", Role.TRAINER);
    private final TokenResponse token = new TokenResponse("jwt", "Bearer", 1800);

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService, authenticationService);
    }

    // ---- registro: sin autenticación, devuelve credenciales y token ----

    @Test
    void createTrainee_returnsCredentialsAndTokenWithoutAuthentication() {
        TraineeDTO dto = new TraineeDTO();
        when(traineeService.createTrainee(dto)).thenReturn(new CreateUserResponseDTO("John.Smith", "pw"));
        when(authenticationService.issueToken("John.Smith", Role.TRAINEE)).thenReturn(token);

        RegistrationResponse response = facade.createTrainee(dto);

        assertThat(response).isEqualTo(new RegistrationResponse("John.Smith", "pw", "jwt", "Bearer", 1800));
        verify(authenticationService, never()).verify(any());
    }

    @Test
    void createTrainer_returnsCredentialsAndTokenWithoutAuthentication() {
        TrainerDTO dto = new TrainerDTO();
        when(trainerService.createTrainer(dto)).thenReturn(new CreateUserResponseDTO("Ana.Torres", "pw"));
        when(authenticationService.issueToken("Ana.Torres", Role.TRAINER)).thenReturn(token);

        RegistrationResponse response = facade.createTrainer(dto);

        assertThat(response).isEqualTo(new RegistrationResponse("Ana.Torres", "pw", "jwt", "Bearer", 1800));
        verify(authenticationService, never()).verify(any());
    }

    // ---- login / cambio de contraseña ----

    @Test
    void login_delegatesAndReturnsToken() {
        Credentials credentials = new Credentials("John.Smith", "pw");
        when(authenticationService.login(credentials)).thenReturn(token);

        assertThat(facade.login(credentials)).isSameAs(token);
    }

    @Test
    void login_invalidCredentials_propagatesAuthenticationException() {
        Credentials credentials = new Credentials("John.Smith", "bad");
        when(authenticationService.login(credentials)).thenThrow(new AuthenticationException(INVALID));

        assertThatThrownBy(() -> facade.login(credentials)).isInstanceOf(AuthenticationException.class).hasMessage(INVALID);
    }

    @Test
    void login_blockedUser_propagatesAccountLockedException() {
        Credentials credentials = new Credentials("John.Smith", "pw");
        when(authenticationService.login(credentials)).thenThrow(new AccountLockedException(300));

        assertThatThrownBy(() -> facade.login(credentials)).isInstanceOf(AccountLockedException.class);
    }

    @Test
    void changePassword_trainee_changesTraineePassword() {
        when(authenticationService.verify(new Credentials("John.Smith", "old"))).thenReturn(Role.TRAINEE);
        when(traineeService.changePassword("John.Smith", "old", "new")).thenReturn(true);

        facade.changePassword("John.Smith", "old", "new");

        verify(traineeService).changePassword("John.Smith", "old", "new");
        verifyNoInteractions(trainerService);
    }

    @Test
    void changePassword_trainer_changesTrainerPassword() {
        when(authenticationService.verify(new Credentials("Ana.Torres", "old"))).thenReturn(Role.TRAINER);
        when(trainerService.changePassword("Ana.Torres", "old", "new")).thenReturn(true);

        facade.changePassword("Ana.Torres", "old", "new");

        verify(trainerService).changePassword("Ana.Torres", "old", "new");
        verifyNoInteractions(traineeService);
    }

    @Test
    void changePassword_wrongOldPassword_throwsAndChangesNothing() {
        when(authenticationService.verify(new Credentials("John.Smith", "bad"))).thenThrow(new AuthenticationException(INVALID));

        assertThatThrownBy(() -> facade.changePassword("John.Smith", "bad", "new"))
                .isInstanceOf(AuthenticationException.class);
        verifyNoInteractions(traineeService, trainerService);
    }

    @Test
    void changePassword_serviceRefuses_throwsAuthenticationException() {
        when(authenticationService.verify(new Credentials("John.Smith", "old"))).thenReturn(Role.TRAINEE);
        when(traineeService.changePassword("John.Smith", "old", "new")).thenReturn(false);

        assertThatThrownBy(() -> facade.changePassword("John.Smith", "old", "new"))
                .isInstanceOf(AuthenticationException.class);
    }

    // ---- trainee ----

    @Test
    void getTrainee_asTrainee_delegates() {
        Trainee t = new Trainee();
        when(traineeService.getTraineeByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThat(facade.getTrainee(john, "John.Smith")).containsSame(t);
    }

    @Test
    void getTraineeTrainers_asTrainee_delegates() {
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.getTrainersOfTrainee("John.Smith")).thenReturn(trainers);

        assertThat(facade.getTraineeTrainers(john, "John.Smith")).isSameAs(trainers);
    }

    @Test
    void updateTrainee_ownAccount_delegates() {
        UpdateTraineeRequest request = new UpdateTraineeRequest("John", "Smith", null, null, true);
        Trainee updated = new Trainee();
        when(traineeService.updateTrainee("John.Smith", request)).thenReturn(updated);

        assertThat(facade.updateTrainee(john, "John.Smith", request)).isSameAs(updated);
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
    }

    @Test
    void deleteTrainee_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.deleteTrainee(john, "Other.User")).isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService);
    }

    @Test
    void setTraineeActive_ownAccount_delegates() {
        facade.setTraineeActive(john, "John.Smith", false);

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
    }

    @Test
    void getTraineeTrainings_otherAccount_throwsSecurityException() {
        assertThatThrownBy(() -> facade.getTraineeTrainings(john, "Other.User", TraineeTrainingCriteria.none()))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(trainingService);
    }

    // ---- trainer ----

    @Test
    void getTrainer_asTrainer_delegates() {
        Trainer t = new Trainer();
        when(trainerService.getTrainerByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        assertThat(facade.getTrainer(ana, "Ana.Torres")).containsSame(t);
    }

    @Test
    void getTrainerTrainees_asTrainer_delegates() {
        List<Trainee> trainees = List.of(new Trainee());
        when(trainerService.getTraineesOfTrainer("Ana.Torres")).thenReturn(trainees);

        assertThat(facade.getTrainerTrainees(ana, "Ana.Torres")).isSameAs(trainees);
    }

    @Test
    void updateTrainer_ownAccount_delegates() {
        UpdateTrainerRequest request = new UpdateTrainerRequest("Ana", "Torres", true);
        Trainer updated = new Trainer();
        when(trainerService.updateTrainer("Ana.Torres", request)).thenReturn(updated);

        assertThat(facade.updateTrainer(ana, "Ana.Torres", request)).isSameAs(updated);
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
    }

    @Test
    void createTraining_asTrainer_delegates() {
        CreateTrainingRequest request =
                new CreateTrainingRequest("John.Smith", "Ana.Torres", "Yoga", LocalDate.of(2026, 12, 1), 60);
        Training created = new Training();
        when(trainingService.createTraining(request)).thenReturn(created);

        assertThat(facade.createTraining(ana, request)).isSameAs(created);
    }

    @Test
    void createTraining_userWhoDoesNotParticipate_throwsSecurityException() {
        CreateTrainingRequest request =
                new CreateTrainingRequest("Other.Trainee", "Other.Trainer", "Yoga", LocalDate.of(2026, 12, 1), 60);

        assertThatThrownBy(() -> facade.createTraining(john, request)).isInstanceOf(SecurityException.class);
        verify(trainingService, never()).createTraining(request);
    }

    @Test
    void getTrainingTypes_anyAuthenticatedUser_delegates() {
        List<TrainingType> types = List.of(new TrainingType("Yoga"));
        when(trainingService.getTrainingTypes()).thenReturn(types);

        assertThat(facade.getTrainingTypes(john)).isSameAs(types);
    }


    // ---- el rol del token decide qué operaciones se pueden hacer ----

    @Test
    void traineeOperations_withTrainerToken_throwSecurityException() {
        assertThatThrownBy(() -> facade.getTrainee(ana, "John.Smith")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> facade.getTraineeTrainers(ana, "John.Smith")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> facade.getTraineeTrainings(ana, "Ana.Torres", TraineeTrainingCriteria.none()))
                .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> facade.deleteTrainee(ana, "Ana.Torres")).isInstanceOf(SecurityException.class);
        verifyNoInteractions(traineeService, trainingService);
    }

    @Test
    void trainerOperations_withTraineeToken_throwSecurityException() {
        assertThatThrownBy(() -> facade.getTrainer(john, "Ana.Torres")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> facade.getTrainerTrainees(john, "Ana.Torres")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> facade.setTrainerActive(john, "John.Smith", true)).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> facade.getTrainerTrainings(john, "John.Smith", TrainerTrainingCriteria.none()))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(trainerService, trainingService);
    }
}
