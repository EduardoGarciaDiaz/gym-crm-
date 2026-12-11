package com.epam.gym_crm.mappers;

import com.epam.gym_crm.dtos.TraineeProfileResponse;
import com.epam.gym_crm.dtos.TraineeSummaryResponse;
import com.epam.gym_crm.dtos.TraineeTrainingResponse;
import com.epam.gym_crm.dtos.TrainerProfileResponse;
import com.epam.gym_crm.dtos.TrainerSummaryResponse;
import com.epam.gym_crm.dtos.TrainerTrainingResponse;
import com.epam.gym_crm.dtos.TrainingTypeResponse;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import org.springframework.stereotype.Component;

import java.util.List;

/** Convierte entidades a las respuestas de la API (nunca se exponen entidades ni contraseñas). */
@Component
public class ProfileMapper {

    public TrainingTypeResponse toTrainingTypeResponse(TrainingType type) {
        return type == null ? null : new TrainingTypeResponse(type.getId(), type.getName());
    }

    public TrainerSummaryResponse toTrainerSummary(Trainer trainer) {
        return new TrainerSummaryResponse(trainer.getUsername(), trainer.getFirstName(), trainer.getLastName(),
                toTrainingTypeResponse(trainer.getSpecialization()));
    }

    public TraineeSummaryResponse toTraineeSummary(Trainee trainee) {
        return new TraineeSummaryResponse(trainee.getUsername(), trainee.getFirstName(), trainee.getLastName());
    }

    public TraineeProfileResponse toTraineeProfile(Trainee trainee, List<Trainer> trainers) {
        return new TraineeProfileResponse(trainee.getUsername(), trainee.getFirstName(), trainee.getLastName(),
                trainee.getDateOfBirth(), trainee.getAddress(), trainee.getIsActive(),
                trainers.stream().map(this::toTrainerSummary).toList());
    }

    public TrainerProfileResponse toTrainerProfile(Trainer trainer, List<Trainee> trainees) {
        return new TrainerProfileResponse(trainer.getUsername(), trainer.getFirstName(), trainer.getLastName(),
                toTrainingTypeResponse(trainer.getSpecialization()), trainer.getIsActive(),
                trainees.stream().map(this::toTraineeSummary).toList());
    }

    public List<TrainerSummaryResponse> toTrainerSummaries(List<Trainer> trainers) {
        return trainers.stream().map(this::toTrainerSummary).toList();
    }

    public List<TrainingTypeResponse> toTrainingTypeResponses(List<TrainingType> types) {
        return types.stream().map(this::toTrainingTypeResponse).toList();
    }

    public TraineeTrainingResponse toTraineeTraining(Training training) {
        return new TraineeTrainingResponse(training.getTrainingName(), training.getTrainingDate(),
                typeName(training), training.getTrainingDuration(), fullName(training.getTrainer()));
    }

    public TrainerTrainingResponse toTrainerTraining(Training training) {
        return new TrainerTrainingResponse(training.getTrainingName(), training.getTrainingDate(),
                typeName(training), training.getTrainingDuration(), fullName(training.getTrainee()));
    }

    private static String typeName(Training training) {
        return training.getTrainingType() == null ? null : training.getTrainingType().getName();
    }

    private static String fullName(com.epam.gym_crm.entities.User user) {
        return user == null ? null : user.getFirstName() + " " + user.getLastName();
    }
}
