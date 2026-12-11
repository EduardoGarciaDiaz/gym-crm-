package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.CreateTrainingRequest;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.facade.GymFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainingControllerTest {

    @Mock
    private GymFacade facade;

    @Test
    void createTraining_delegatesToFacadeAndReturns200() {
        TrainingController controller = new TrainingController();
        controller.setGymFacade(facade);
        Credentials auth = new Credentials("Ana.Torres", "pw");
        CreateTrainingRequest request =
                new CreateTrainingRequest("John.Smith", "Ana.Torres", "Morning Yoga", LocalDate.of(2026, 12, 1), 60);

        ResponseEntity<Void> response = controller.createTraining(auth, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(facade).createTraining(auth, request);
    }
}
