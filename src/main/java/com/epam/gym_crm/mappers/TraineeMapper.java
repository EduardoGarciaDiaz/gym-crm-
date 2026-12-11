package com.epam.gym_crm.mappers;

import com.epam.gym_crm.dtos.TraineeDTO;
import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.entities.Trainee;
import org.springframework.stereotype.Component;

@Component
public class TraineeMapper {
    public Trainee dtoToTrainee(TraineeDTO dto) {
        if (dto == null) {
            throw new NullPointerException("TraineeDTO can not be null");
        }

        Trainee trainee = new Trainee();

        trainee.setFirstName(dto.getFirstName());
        trainee.setLastName(dto.getLastName());
        trainee.setDateOfBirth(dto.getDateOfBirth());
        trainee.setAddress(dto.getAddress());

        return trainee;
    }

    public void updateTraineeFromRequest(UpdateTraineeRequest dto, Trainee trainee) {
        if (dto == null || trainee == null) {
            throw new IllegalArgumentException("Arguments UpdateTraineeRequest and Trainee cannot be null");
        }

        trainee.setFirstName(dto.firstName());
        trainee.setLastName(dto.lastName());
        trainee.setDateOfBirth(dto.dateOfBirth());
        trainee.setAddress(dto.address());
        trainee.setIsActive(dto.isActive());
    }
}
