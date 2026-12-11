package com.epam.gym_crm.exceptions;

/** La operación no tiene efecto porque el recurso ya está en el estado pedido (se responde 409). */
public class StateConflictException extends RuntimeException {
    public StateConflictException(String message) {
        super(message);
    }
}
