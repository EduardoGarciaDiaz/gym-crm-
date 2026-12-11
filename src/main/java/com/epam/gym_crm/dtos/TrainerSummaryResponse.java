package com.epam.gym_crm.dtos;

public record TrainerSummaryResponse(String username, String firstName, String lastName,
                                     TrainingTypeResponse specialization) {
}
