package com.epam.gym_crm.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record TrainerProfileResponse(String username, String firstName, String lastName,
                                     TrainingTypeResponse specialization, @JsonProperty("isActive") boolean isActive,
                                     List<TraineeSummaryResponse> trainees) {
}
