package com.epam.gym_crm.dtos;

import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank String username,
        @NotBlank String oldPassword,
        @NotBlank String newPassword) {

    /** Evita que las contraseñas aparezcan en logs si se imprime el record. */
    @Override
    public String toString() {
        return "ChangePasswordRequest[username=" + username + ", oldPassword=***, newPassword=***]";
    }
}
