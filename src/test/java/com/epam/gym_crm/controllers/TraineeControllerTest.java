package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ActiveRequest;
import com.epam.gym_crm.dtos.RegistrationResponse;
import com.epam.gym_crm.dtos.TraineeDTO;
import com.epam.gym_crm.dtos.TraineeProfileResponse;
import com.epam.gym_crm.dtos.TraineeTrainingCriteria;
import com.epam.gym_crm.dtos.TraineeTrainingResponse;
import com.epam.gym_crm.dtos.TrainerSummaryResponse;
import com.epam.gym_crm.dtos.TrainerUsernameRequest;
import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.dtos.UpdateTraineeTrainersRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.facade.GymFacade;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.security.Role;
import com.epam.gym_crm.mappers.ProfileMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {

    @Mock
    private GymFacade facade;

    private TraineeController controller;
    private final CurrentUser auth = new CurrentUser("John.Smith", Role.TRAINEE);

    @BeforeEach
    void setUp() {
        controller = new TraineeController();
        controller.setGymFacade(facade);
        controller.setProfileMapper(new ProfileMapper());
    }

    private Trainee trainee() {
        Trainee t = new Trainee();
        t.setFirstName("John");
        t.setLastName("Smith");
        t.setUsername("John.Smith");
        t.setPassword("pw");
        t.setIsActive(true);
        return t;
    }

    @Test
    void createTrainee_returns201WithGeneratedCredentials() {
        TraineeDTO dto = new TraineeDTO("John", "Smith", null, null);
        RegistrationResponse registration = new RegistrationResponse("John.Smith", "abc", "jwt", "Bearer", 1800);
        when(facade.createTrainee(dto)).thenReturn(registration);

        ResponseEntity<RegistrationResponse> response = controller.createTrainee(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(registration);
    }

    @Test
    void getTrainee_existing_returns200WithProfileAndTrainers() {
        Trainer trainer = new Trainer();
        trainer.setUsername("Ana.Torres");
        when(facade.getTrainee(auth, "John.Smith")).thenReturn(Optional.of(trainee()));
        when(facade.getTraineeTrainers(auth, "John.Smith")).thenReturn(List.of(trainer));

        ResponseEntity<TraineeProfileResponse> response = controller.getTrainee(auth, "John.Smith");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().username()).isEqualTo("John.Smith");
        assertThat(response.getBody().trainers()).extracting("username").containsExactly("Ana.Torres");
    }

    @Test
    void getTrainee_unknown_throwsNoSuchElement() {
        when(facade.getTrainee(auth, "No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.getTrainee(auth, "No.Existe"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void updateTrainee_returns200WithUpdatedProfile() {
        UpdateTraineeRequest request = new UpdateTraineeRequest("John", "Smith", null, null, true);
        when(facade.updateTrainee(auth, "John.Smith", request)).thenReturn(trainee());
        when(facade.getTraineeTrainers(auth, "John.Smith")).thenReturn(List.of());

        ResponseEntity<TraineeProfileResponse> response = controller.updateTrainee(auth, "John.Smith", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().firstName()).isEqualTo("John");
        assertThat(response.getBody().trainers()).isEmpty();
    }

    @Test
    void deleteTrainee_deleted_returns200() {
        when(facade.deleteTrainee(auth, "John.Smith")).thenReturn(true);

        assertThat(controller.deleteTrainee(auth, "John.Smith").getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void deleteTrainee_nothingDeleted_throwsNoSuchElement() {
        when(facade.deleteTrainee(auth, "John.Smith")).thenReturn(false);

        assertThatThrownBy(() -> controller.deleteTrainee(auth, "John.Smith"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void setStatus_delegatesWithRequestedState() {
        ResponseEntity<Void> response = controller.setStatus(auth, "John.Smith", new ActiveRequest(false));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(facade).setTraineeActive(auth, "John.Smith", false);
    }

    @Test
    void getUnassignedTrainers_returnsTrainerSummaries() {
        Trainer ana = new Trainer();
        ana.setUsername("Ana.Torres");
        ana.setFirstName("Ana");
        ana.setLastName("Torres");
        ana.setSpecialization(new TrainingType("Yoga"));
        when(facade.getUnassignedTrainers(auth, "John.Smith")).thenReturn(List.of(ana));

        ResponseEntity<List<TrainerSummaryResponse>> response = controller.getUnassignedTrainers(auth, "John.Smith");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).username()).isEqualTo("Ana.Torres");
        assertThat(response.getBody().get(0).specialization().name()).isEqualTo("Yoga");
    }

    @Test
    void updateTrainers_passesUsernamesAndReturnsNewList() {
        Trainer ana = new Trainer();
        ana.setUsername("Ana.Torres");
        UpdateTraineeTrainersRequest request =
                new UpdateTraineeTrainersRequest(List.of(new TrainerUsernameRequest("Ana.Torres")));
        when(facade.updateTraineeTrainers(auth, "John.Smith", List.of("Ana.Torres"))).thenReturn(List.of(ana));

        ResponseEntity<List<TrainerSummaryResponse>> response = controller.updateTrainers(auth, "John.Smith", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).extracting("username").containsExactly("Ana.Torres");
    }

    @Test
    void getTrainings_buildsCriteriaFromParametersAndMapsResponse() {
        Trainer ana = new Trainer();
        ana.setFirstName("Ana");
        ana.setLastName("Torres");
        Training training = new Training();
        training.setTrainer(ana);
        training.setTrainingName("Morning Yoga");
        training.setTrainingType(new TrainingType("Yoga"));
        training.setTrainingDate(LocalDate.of(2026, 12, 1));
        training.setTrainingDuration(60);
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(facade.getTraineeTrainings(auth, "John.Smith", new TraineeTrainingCriteria(from, to, "ana", "Yoga")))
                .thenReturn(List.of(training));

        ResponseEntity<List<TraineeTrainingResponse>> response =
                controller.getTrainings(auth, "John.Smith", from, to, "ana", "Yoga");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        TraineeTrainingResponse item = response.getBody().get(0);
        assertThat(item.trainingName()).isEqualTo("Morning Yoga");
        assertThat(item.trainingType()).isEqualTo("Yoga");
        assertThat(item.trainingDuration()).isEqualTo(60);
        assertThat(item.trainerName()).isEqualTo("Ana Torres");
    }

    @Test
    void getTrainings_fromAfterTo_throwsIllegalArgument() {
        assertThatThrownBy(() -> controller.getTrainings(auth, "John.Smith",
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
