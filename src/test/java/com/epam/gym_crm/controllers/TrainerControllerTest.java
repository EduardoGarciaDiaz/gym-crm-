package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ActiveRequest;
import com.epam.gym_crm.dtos.RegistrationResponse;
import com.epam.gym_crm.dtos.TrainerDTO;
import com.epam.gym_crm.dtos.TrainerProfileResponse;
import com.epam.gym_crm.dtos.TrainerTrainingCriteria;
import com.epam.gym_crm.dtos.TrainerTrainingResponse;
import com.epam.gym_crm.dtos.UpdateTrainerRequest;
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
class TrainerControllerTest {

    @Mock
    private GymFacade facade;

    private TrainerController controller;
    private final CurrentUser auth = new CurrentUser("Ana.Torres", Role.TRAINER);

    @BeforeEach
    void setUp() {
        controller = new TrainerController();
        controller.setGymFacade(facade);
        controller.setProfileMapper(new ProfileMapper());
    }

    private Trainer trainer() {
        Trainer t = new Trainer();
        t.setFirstName("Ana");
        t.setLastName("Torres");
        t.setUsername("Ana.Torres");
        t.setIsActive(true);
        t.setSpecialization(new TrainingType("Yoga"));
        return t;
    }

    @Test
    void createTrainer_returns201WithGeneratedCredentials() {
        TrainerDTO dto = new TrainerDTO("Ana", "Torres", "Yoga");
        when(facade.createTrainer(dto)).thenReturn(new RegistrationResponse("Ana.Torres", "abc", "jwt", "Bearer", 1800));

        ResponseEntity<RegistrationResponse> response = controller.createTrainer(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().username()).isEqualTo("Ana.Torres");
        assertThat(response.getBody().accessToken()).isEqualTo("jwt");
    }

    @Test
    void getTrainer_existing_returns200WithProfileAndTrainees() {
        Trainee trainee = new Trainee();
        trainee.setUsername("John.Smith");
        when(facade.getTrainer(auth, "Ana.Torres")).thenReturn(Optional.of(trainer()));
        when(facade.getTrainerTrainees(auth, "Ana.Torres")).thenReturn(List.of(trainee));

        ResponseEntity<TrainerProfileResponse> response = controller.getTrainer(auth, "Ana.Torres");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().specialization().name()).isEqualTo("Yoga");
        assertThat(response.getBody().trainees()).extracting("username").containsExactly("John.Smith");
    }

    @Test
    void getTrainer_unknown_throwsNoSuchElement() {
        when(facade.getTrainer(auth, "No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.getTrainer(auth, "No.Existe"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void updateTrainer_returns200WithUpdatedProfile() {
        UpdateTrainerRequest request = new UpdateTrainerRequest("Ana", "Torres", true);
        when(facade.updateTrainer(auth, "Ana.Torres", request)).thenReturn(trainer());
        when(facade.getTrainerTrainees(auth, "Ana.Torres")).thenReturn(List.of());

        ResponseEntity<TrainerProfileResponse> response = controller.updateTrainer(auth, "Ana.Torres", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().username()).isEqualTo("Ana.Torres");
        assertThat(response.getBody().accessToken()).isEqualTo("jwt");
        assertThat(response.getBody().trainees()).isEmpty();
    }

    @Test
    void setStatus_delegatesWithRequestedState() {
        ResponseEntity<Void> response = controller.setStatus(auth, "Ana.Torres", new ActiveRequest(true));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(facade).setTrainerActive(auth, "Ana.Torres", true);
    }

    @Test
    void getTrainings_buildsCriteriaFromParametersAndMapsResponse() {
        Trainee john = new Trainee();
        john.setFirstName("John");
        john.setLastName("Smith");
        Training training = new Training();
        training.setTrainee(john);
        training.setTrainingName("Morning Yoga");
        training.setTrainingType(new TrainingType("Yoga"));
        training.setTrainingDate(LocalDate.of(2026, 12, 1));
        training.setTrainingDuration(45);
        when(facade.getTrainerTrainings(auth, "Ana.Torres", new TrainerTrainingCriteria(null, null, "john")))
                .thenReturn(List.of(training));

        ResponseEntity<List<TrainerTrainingResponse>> response =
                controller.getTrainings(auth, "Ana.Torres", null, null, "john");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        TrainerTrainingResponse item = response.getBody().get(0);
        assertThat(item.trainingName()).isEqualTo("Morning Yoga");
        assertThat(item.trainingType()).isEqualTo("Yoga");
        assertThat(item.trainingDuration()).isEqualTo(45);
        assertThat(item.traineeName()).isEqualTo("John Smith");
    }

    @Test
    void getTrainings_fromAfterTo_throwsIllegalArgument() {
        assertThatThrownBy(() -> controller.getTrainings(auth, "Ana.Torres",
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
