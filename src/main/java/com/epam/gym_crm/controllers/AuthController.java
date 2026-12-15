package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ChangePasswordRequest;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.dtos.TokenResponse;
import com.epam.gym_crm.facade.GymFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/login")
@Tag(name = "Login", description = "Login con JWT y cambio de contraseña. El logout es POST /api/v1/logout con el token en el header Authorization.")
public class AuthController {

    private GymFacade gymFacade;

    @Autowired
    public void setGymFacade(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @Operation(summary = "Login",
            description = "Comprueba usuario y contraseña (trainee o trainer) y devuelve un token JWT. El enunciado pide GET "
                    + "con parámetros; prefiere POST, porque una contraseña en la URL queda en logs e historiales. "
                    + "3 intentos fallidos bloquean el username 5 minutos.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciales correctas, devuelve el token"),
            @ApiResponse(responseCode = "400", description = "Falta algún parámetro"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "429", description = "Usuario bloqueado por demasiados intentos fallidos")
    })
    @GetMapping
    public ResponseEntity<TokenResponse> login(@RequestParam String username, @RequestParam String password) {
        return ResponseEntity.ok(gymFacade.login(new Credentials(username, password)));
    }

    @Operation(summary = "Login (POST)",
            description = "Igual que el GET, con las credenciales en el cuerpo JSON.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciales correctas, devuelve el token"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "429", description = "Usuario bloqueado por demasiados intentos fallidos")
    })
    @PostMapping
    public ResponseEntity<TokenResponse> loginWithBody(@RequestBody Credentials credentials) {
        return ResponseEntity.ok(gymFacade.login(credentials));
    }

    @Operation(summary = "Cambiar la contraseña",
            description = "La contraseña actual se usa como autenticación (trainee o trainer).",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contraseña cambiada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Usuario o contraseña actual incorrectos")
    })
    @PutMapping
    public ResponseEntity<Void> changePassword(@RequestBody @Valid ChangePasswordRequest request) {
        gymFacade.changePassword(request.username(), request.oldPassword(), request.newPassword());
        return ResponseEntity.ok().build();
    }
}
