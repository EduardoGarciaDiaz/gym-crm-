package com.epam.gym_crm.dtos;

import jakarta.validation.constraints.NotBlank;

public record TrainerUsernameRequest(@NotBlank String username) {
}
