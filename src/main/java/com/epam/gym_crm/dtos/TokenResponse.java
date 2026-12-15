package com.epam.gym_crm.dtos;

/** Token JWT que el cliente debe enviar como {@code Authorization: Bearer <accessToken>}. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

    @Override
    public String toString() {
        return "TokenResponse[accessToken=***, tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
