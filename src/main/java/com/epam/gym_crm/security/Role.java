package com.epam.gym_crm.security;

import java.util.Optional;

/** Rol de un usuario. Se guarda en el JWT (claim "role") y se convierte en la autoridad ROLE_TRAINEE / ROLE_TRAINER. */
public enum Role {
    TRAINEE,
    TRAINER;

    private static final String PREFIX = "ROLE_";

    public String authority() {
        return PREFIX + name();
    }

    public static Optional<Role> fromAuthority(String authority) {
        if (authority == null || !authority.startsWith(PREFIX)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Role.valueOf(authority.substring(PREFIX.length())));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
