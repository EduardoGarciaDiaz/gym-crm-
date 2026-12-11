package com.epam.gym_crm.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

/** Cuerpo del PATCH que activa o desactiva un perfil. */
public record ActiveRequest(@NotNull @JsonProperty("isActive") Boolean isActive) {
}
