package com.epam.gym_crm.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Cuerpo del POST de training. El tipo de training se toma de la especialización del trainer. */
public record CreateTrainingRequest(
        @NotBlank String traineeUsername,
        @NotBlank String trainerUsername,
        @NotBlank @Size(max = 100) String trainingName,
        @NotNull LocalDate trainingDate,
        @NotNull @Positive Integer trainingDuration) {
}
