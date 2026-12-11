package com.epam.gym_crm.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Lista completa de trainers que debe quedar asignada al trainee (puede estar vacía). */
public record UpdateTraineeTrainersRequest(@NotNull List<@NotNull @Valid TrainerUsernameRequest> trainers) {
}
