package com.epam.gym_crm.dtos;

/** Respuesta de crear un trainee o un trainer: credenciales generadas y token para empezar a usar la API. */
public record RegistrationResponse(String username, String password, String accessToken, String tokenType, long expiresIn) {

    public static RegistrationResponse of(CreateUserResponseDTO created, TokenResponse token) {
        return new RegistrationResponse(created.username(), created.password(),
                token.accessToken(), token.tokenType(), token.expiresIn());
    }

    @Override
    public String toString() {
        return "RegistrationResponse[username=" + username + ", password=***, accessToken=***]";
    }
}
