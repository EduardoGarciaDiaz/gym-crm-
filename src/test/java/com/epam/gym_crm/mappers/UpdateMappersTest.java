package com.epam.gym_crm.mappers;

import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.dtos.UpdateTrainerRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.TrainingType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateMappersTest {

    @Test
    void updateTraineeFromRequest_overwritesEditableFieldsAndKeepsUsernameAndPassword() {
        Trainee trainee = new Trainee();
        trainee.setUsername("John.Smith");
        trainee.setPassword("pw");
        trainee.setIsActive(true);

        new TraineeMapper().updateTraineeFromRequest(
                new UpdateTraineeRequest("Johnny", "Smithson", LocalDate.of(1999, 5, 5), "Calle 2", false), trainee);

        assertThat(trainee.getFirstName()).isEqualTo("Johnny");
        assertThat(trainee.getLastName()).isEqualTo("Smithson");
        assertThat(trainee.getDateOfBirth()).isEqualTo(LocalDate.of(1999, 5, 5));
        assertThat(trainee.getAddress()).isEqualTo("Calle 2");
        assertThat(trainee.getIsActive()).isFalse();
        assertThat(trainee.getUsername()).isEqualTo("John.Smith");
        assertThat(trainee.getPassword()).isEqualTo("pw");
    }

    @Test
    void updateTraineeFromRequest_nullArguments_throw() {
        assertThatThrownBy(() -> new TraineeMapper().updateTraineeFromRequest(null, new Trainee()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateTrainerFromRequest_keepsSpecialization() {
        TrainingType yoga = new TrainingType("Yoga");
        Trainer trainer = new Trainer();
        trainer.setSpecialization(yoga);
        trainer.setIsActive(true);

        new TrainerMapper().updateTrainerFromRequest(new UpdateTrainerRequest("Anita", "Torres", false), trainer);

        assertThat(trainer.getFirstName()).isEqualTo("Anita");
        assertThat(trainer.getLastName()).isEqualTo("Torres");
        assertThat(trainer.getIsActive()).isFalse();
        assertThat(trainer.getSpecialization()).isSameAs(yoga);
    }

    @Test
    void updateTrainerFromRequest_nullArguments_throw() {
        assertThatThrownBy(() -> new TrainerMapper().updateTrainerFromRequest(null, new Trainer()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
