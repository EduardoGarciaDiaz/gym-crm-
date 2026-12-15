package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.TrainingTypeResponse;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.facade.GymFacade;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.security.Role;
import com.epam.gym_crm.mappers.ProfileMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeControllerTest {

    @Mock
    private GymFacade facade;

    @Test
    void getTrainingTypes_returnsIdAndName() {
        TrainingTypeController controller = new TrainingTypeController();
        controller.setGymFacade(facade);
        controller.setProfileMapper(new ProfileMapper());
        CurrentUser auth = new CurrentUser("John.Smith", Role.TRAINEE);
        TrainingType yoga = new TrainingType("Yoga");
        yoga.setId(2L);
        when(facade.getTrainingTypes(auth)).thenReturn(List.of(yoga));

        ResponseEntity<List<TrainingTypeResponse>> response = controller.getTrainingTypes(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(new TrainingTypeResponse(2L, "Yoga"));
    }
}
