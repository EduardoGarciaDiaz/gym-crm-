package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ActiveRequest;
import com.epam.gym_crm.dtos.RegistrationResponse;
import com.epam.gym_crm.dtos.TraineeDTO;
import com.epam.gym_crm.dtos.TraineeProfileResponse;
import com.epam.gym_crm.dtos.TraineeTrainingCriteria;
import com.epam.gym_crm.dtos.TraineeTrainingResponse;
import com.epam.gym_crm.dtos.TrainerSummaryResponse;
import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.dtos.UpdateTraineeTrainersRequest;
import com.epam.gym_crm.dtos.TrainerUsernameRequest;
import com.epam.gym_crm.entities.Trainee;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/trainees")
@Tag(name = "Trainees", description = "Registro y gestión de perfiles de trainee")
@SecurityRequirement(name = "bearerAuth")
public class TraineeController {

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

    @Operation(summary = "Registrar un trainee", description = "No requiere autenticación. Devuelve el username y la contraseña generados y un token JWT.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PostMapping
    public ResponseEntity<RegistrationResponse> createTrainee(@RequestBody @Valid TraineeDTO traineeDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gymFacade.createTrainee(traineeDTO));
    }

    @Operation(summary = "Obtener el perfil de un trainee", description = "Incluye la lista de trainers asignados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil encontrado"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "404", description = "Trainee no encontrado")
    })
    @GetMapping("/{username}")
    public ResponseEntity<TraineeProfileResponse> getTrainee(@Parameter(hidden = true) CurrentUser auth,
                                                             @PathVariable String username) {
        Trainee trainee = gymFacade.getTrainee(auth, username)
                .orElseThrow(() -> new NoSuchElementException("Trainee not found: " + username));
        return ResponseEntity.ok(profileMapper.toTraineeProfile(trainee, gymFacade.getTraineeTrainers(auth, username)));
    }

    @Operation(summary = "Actualizar el perfil de un trainee", description = "Solo el propio trainee. El username no se puede cambiar.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta")
    })
    @PutMapping("/{username}")
    public ResponseEntity<TraineeProfileResponse> updateTrainee(@Parameter(hidden = true) CurrentUser auth,
                                                                @PathVariable String username,
                                                                @RequestBody @Valid UpdateTraineeRequest request) {
        Trainee updated = gymFacade.updateTrainee(auth, username, request);
        return ResponseEntity.ok(profileMapper.toTraineeProfile(updated, gymFacade.getTraineeTrainers(auth, username)));
    }

    @Operation(summary = "Borrar el perfil de un trainee", description = "Borrado físico; elimina también sus trainings.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee borrado"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta")
    })
    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteTrainee(@Parameter(hidden = true) CurrentUser auth, @PathVariable String username) {
        if (!gymFacade.deleteTrainee(auth, username)) {
            throw new NoSuchElementException("Trainee not found: " + username);
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Activar o desactivar un trainee",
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
        gymFacade.setTraineeActive(auth, username, request.isActive());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Trainers activos sin asignar al trainee")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de trainers"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta")
    })
    @GetMapping("/{username}/unassigned-trainers")
    public ResponseEntity<List<TrainerSummaryResponse>> getUnassignedTrainers(@Parameter(hidden = true) CurrentUser auth,
                                                                              @PathVariable String username) {
        return ResponseEntity.ok(profileMapper.toTrainerSummaries(gymFacade.getUnassignedTrainers(auth, username)));
    }

    @Operation(summary = "Actualizar la lista de trainers del trainee",
            description = "Reemplaza la lista completa. Si algún trainer no existe responde 404 y no cambia nada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta"),
            @ApiResponse(responseCode = "404", description = "Algún trainer no existe")
    })
    @PutMapping("/{username}/trainers")
    public ResponseEntity<List<TrainerSummaryResponse>> updateTrainers(@Parameter(hidden = true) CurrentUser auth,
                                                                       @PathVariable String username,
                                                                       @RequestBody @Valid UpdateTraineeTrainersRequest request) {
        List<String> usernames = request.trainers().stream().map(TrainerUsernameRequest::username).toList();
        return ResponseEntity.ok(profileMapper.toTrainerSummaries(gymFacade.updateTraineeTrainers(auth, username, usernames)));
    }

    @Operation(summary = "Lista de trainings del trainee", description = "Todos los filtros son opcionales.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de trainings"),
            @ApiResponse(responseCode = "400", description = "Filtros inválidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas"),
            @ApiResponse(responseCode = "403", description = "No es tu cuenta")
    })
    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TraineeTrainingResponse>> getTrainings(
            @Parameter(hidden = true) CurrentUser auth,
            @PathVariable String username,
            @Parameter(description = "Fecha inicial (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Fecha final (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Nombre del trainer (coincidencia parcial)")
            @RequestParam(required = false) String trainerName,
            @Parameter(description = "Nombre del tipo de training")
            @RequestParam(required = false) String trainingType) {
        TraineeTrainingCriteria criteria = new TraineeTrainingCriteria(periodFrom, periodTo, trainerName, trainingType);
        return ResponseEntity.ok(gymFacade.getTraineeTrainings(auth, username, criteria).stream()
                .map(profileMapper::toTraineeTraining)
                .toList());
    }
}
