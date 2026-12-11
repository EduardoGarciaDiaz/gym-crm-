package com.epam.gym_crm.dtos;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(Instant timestamp,
                            int status,
                            String error,
                            String message,
                            List<String> details) {
}
