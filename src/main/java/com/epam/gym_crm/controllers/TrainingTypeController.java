package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.TrainingTypeResponse;
import com.epam.gym_crm.facade.GymFacade;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.mappers.ProfileMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/training-types")
@Tag(name = "Training types", description = "Lista constante de tipos de training")
@SecurityRequirement(name = "bearerAuth")
public class TrainingTypeController {

    private GymFacade gymFacade;
    private ProfileMapper profileMapper;

    @Autowired
    public void setGymFacade(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @Autowired
    public void setProfileMapper(ProfileMapper profileMapper) {
        this.profileMapper = profileMapper;
    }

    @Operation(summary = "Obtener los tipos de training")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de tipos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas")
    })
    @GetMapping
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(@Parameter(hidden = true) CurrentUser auth) {
        return ResponseEntity.ok(profileMapper.toTrainingTypeResponses(gymFacade.getTrainingTypes(auth)));
    }
}
