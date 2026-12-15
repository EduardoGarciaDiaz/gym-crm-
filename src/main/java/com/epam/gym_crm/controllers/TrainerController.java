package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ActiveRequest;
import com.epam.gym_crm.dtos.RegistrationResponse;
import com.epam.gym_crm.dtos.TrainerDTO;
import com.epam.gym_crm.dtos.TrainerProfileResponse;
import com.epam.gym_crm.dtos.TrainerTrainingCriteria;
import com.epam.gym_crm.dtos.TrainerTrainingResponse;
import com.epam.gym_crm.dtos.UpdateTrainerRequest;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.facade.GymFacade;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.mappers.ProfileMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/v1/trainers")
@Tag(name = "Trainers", description = "Registro y gestión de perfiles de trainer")
@SecurityRequirement(name = "bearerAuth")
public class TrainerController {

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

    @Operation(summary = "Registrar un trainer", description = "No requiere autenticación. Devuelve el username y la contraseña generados y un token JWT.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainer creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "El tipo de training no existe")
    })
    @PostMapping
    public ResponseEntity<RegistrationResponse> createTrainer(@RequestBody @Valid TrainerDTO trainerDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gymFacade.createTrainer(trainerDTO));
    }

    @Operation(summary = "Obtener el perfil de un trainer", description = "Incluye la lista de trainees asignados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil encontrado"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "404", description = "Trainer no encontrado")
    })
    @GetMapping("/{username}")
    public ResponseEntity<TrainerProfileResponse> getTrainer(@Parameter(hidden = true) CurrentUser auth,
                                                             @PathVariable String username) {
        Trainer trainer = gymFacade.getTrainer(auth, username)
                .orElseThrow(() -> new NoSuchElementException("Trainer not found: " + username));
        return ResponseEntity.ok(profileMapper.toTrainerProfile(trainer, gymFacade.getTrainerTrainees(auth, username)));
    }

    @Operation(summary = "Actualizar el perfil de un trainer",
            description = "Solo el propio trainer. La especialización es de solo lectura y el username no se puede cambiar.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta")
    })
    @PutMapping("/{username}")
    public ResponseEntity<TrainerProfileResponse> updateTrainer(@Parameter(hidden = true) CurrentUser auth,
                                                                @PathVariable String username,
                                                                @RequestBody @Valid UpdateTrainerRequest request) {
        Trainer updated = gymFacade.updateTrainer(auth, username, request);
        return ResponseEntity.ok(profileMapper.toTrainerProfile(updated, gymFacade.getTrainerTrainees(auth, username)));
    }

    @Operation(summary = "Activar o desactivar un trainer",
            description = "No es idempotente: si ya está en el estado pedido responde 409.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado cambiado"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta"),
            @ApiResponse(responseCode = "409", description = "Ya estaba en ese estado")
    })
    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> setStatus(@Parameter(hidden = true) CurrentUser auth,
                                          @PathVariable String username,
                                          @RequestBody @Valid ActiveRequest request) {
        gymFacade.setTrainerActive(auth, username, request.isActive());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Lista de trainings del trainer", description = "Todos los filtros son opcionales.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de trainings"),
            @ApiResponse(responseCode = "400", description = "Filtros inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta")
    })
    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TrainerTrainingResponse>> getTrainings(
            @Parameter(hidden = true) CurrentUser auth,
            @PathVariable String username,
            @Parameter(description = "Fecha inicial (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Fecha final (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Nombre del trainee (coincidencia parcial)")
            @RequestParam(required = false) String traineeName) {
        TrainerTrainingCriteria criteria = new TrainerTrainingCriteria(periodFrom, periodTo, traineeName);
        return ResponseEntity.ok(gymFacade.getTrainerTrainings(auth, username, criteria).stream()
                .map(profileMapper::toTrainerTraining)
                .toList());
    }
}
