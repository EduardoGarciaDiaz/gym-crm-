package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.CreateTrainingRequest;
import com.epam.gym_crm.facade.GymFacade;
import com.epam.gym_crm.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trainings")
@Tag(name = "Trainings", description = "Alta de trainings (no se pueden editar ni borrar por REST)")
@SecurityRequirement(name = "bearerAuth")
public class TrainingController {

    private GymFacade gymFacade;

    @Autowired
    public void setGymFacade(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @Operation(summary = "Agregar un training",
            description = "Solo el trainee o el trainer del training. El tipo es la especialización del trainer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No participas en este training"),
            @ApiResponse(responseCode = "404", description = "Trainee o trainer no encontrado")
    })
    @PostMapping
    public ResponseEntity<Void> createTraining(@Parameter(hidden = true) CurrentUser auth,
                                               @RequestBody @Valid CreateTrainingRequest request) {
        gymFacade.createTraining(auth, request);
        return ResponseEntity.ok().build();
    }
}
