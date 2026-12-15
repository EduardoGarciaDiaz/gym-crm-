package com.epam.gym_crm.security;

/** El usuario autenticado de la petición actual, tomado del JWT validado por Spring Security. */
public record CurrentUser(String username, Role role) {

    public void requireTrainee() {
        if (role != Role.TRAINEE) {
            throw new SecurityException("This operation is only available to trainees");
        }
    }

    public void requireTrainer() {
        if (role != Role.TRAINER) {
            throw new SecurityException("This operation is only available to trainers");
        }
    }
}
