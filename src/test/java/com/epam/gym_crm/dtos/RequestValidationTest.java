package com.epam.gym_crm.dtos;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Los controllers se prueban llamando a los métodos directamente, así que las reglas de validación se prueban aquí. */
class RequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static Set<String> invalidFields(Object target) {
        return validator.validate(target).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void updateTraineeRequest_valid() {
        assertThat(invalidFields(new UpdateTraineeRequest("John", "Smith", null, null, true))).isEmpty();
    }

    @Test
    void updateTraineeRequest_missingIsActiveBlankNamesAndFutureBirthdate() {
        UpdateTraineeRequest request = new UpdateTraineeRequest(" ", "", LocalDate.now().plusDays(1), null, null);

        assertThat(invalidFields(request)).containsExactlyInAnyOrder("firstName", "lastName", "dateOfBirth", "isActive");
    }

    @Test
    void updateTrainerRequest_requiresNamesAndIsActive() {
        assertThat(invalidFields(new UpdateTrainerRequest("Ana", "Torres", true))).isEmpty();
        assertThat(invalidFields(new UpdateTrainerRequest(null, "", null)))
                .containsExactlyInAnyOrder("firstName", "lastName", "isActive");
    }

    @Test
    void createTrainingRequest_valid() {
        assertThat(invalidFields(new CreateTrainingRequest("John.Smith", "Ana.Torres", "Yoga", LocalDate.of(2026, 12, 1), 60)))
                .isEmpty();
    }

    @Test
    void createTrainingRequest_allFieldsRequiredAndDurationPositive() {
        assertThat(invalidFields(new CreateTrainingRequest(null, " ", "", null, null)))
                .containsExactlyInAnyOrder("traineeUsername", "trainerUsername", "trainingName", "trainingDate", "trainingDuration");
        assertThat(invalidFields(new CreateTrainingRequest("a", "b", "c", LocalDate.of(2026, 12, 1), 0)))
                .containsExactly("trainingDuration");
    }

    @Test
    void changePasswordRequest_allFieldsRequired() {
        assertThat(invalidFields(new ChangePasswordRequest("John.Smith", "old", "new"))).isEmpty();
        assertThat(invalidFields(new ChangePasswordRequest("", null, " ")))
                .containsExactlyInAnyOrder("username", "oldPassword", "newPassword");
    }

    @Test
    void changePasswordRequest_toStringHidesPasswords() {
        assertThat(new ChangePasswordRequest("John.Smith", "old123", "new456").toString())
                .doesNotContain("old123")
                .doesNotContain("new456");
    }

    @Test
    void activeRequest_requiresIsActive() {
        assertThat(invalidFields(new ActiveRequest(false))).isEmpty();
        assertThat(invalidFields(new ActiveRequest(null))).containsExactly("isActive");
    }

    @Test
    void updateTraineeTrainersRequest_listRequiredButMayBeEmpty() {
        assertThat(invalidFields(new UpdateTraineeTrainersRequest(List.of()))).isEmpty();
        assertThat(invalidFields(new UpdateTraineeTrainersRequest(null))).containsExactly("trainers");
    }

    @Test
    void updateTraineeTrainersRequest_eachTrainerUsernameRequired() {
        Set<ConstraintViolation<UpdateTraineeTrainersRequest>> violations = validator.validate(
                new UpdateTraineeTrainersRequest(List.of(new TrainerUsernameRequest("Ana.Torres"), new TrainerUsernameRequest(" "))));

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath().toString()).contains("trainers[1].username");
    }
}
