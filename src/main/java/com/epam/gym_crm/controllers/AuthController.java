package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ChangePasswordRequest;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.facade.GymFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/login")
@Tag(name = "Login", description = "Comprobación de credenciales y cambio de contraseña")
public class AuthController {

    private GymFacade gymFacade;

    @Autowired
    public void setGymFacade(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @Operation(summary = "Login",
            description = "Comprueba usuario y contraseña (trainee o trainer). El enunciado pide GET con parámetros; "
                    + "en un API real la contraseña no debería ir en la URL.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciales correctas"),
            @ApiResponse(responseCode = "400", description = "Falta algún parámetro"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas")
    })
    @GetMapping
    public ResponseEntity<Void> login(@RequestParam String username, @RequestParam String password) {
        gymFacade.login(new Credentials(username, password));
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Cambiar la contraseña",
            description = "La contraseña actual se usa como autenticación (trainee o trainer).")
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
