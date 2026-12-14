package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.CreateTrainingRequest;
import com.epam.gym_crm.dtos.TraineeTrainingCriteria;
import com.epam.gym_crm.dtos.TrainerTrainingCriteria;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
import com.epam.gym_crm.repositories.ITrainingRepository;
import com.epam.gym_crm.repositories.ITrainingTypeRepository;
import com.epam.gym_crm.metrics.GymMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    @Mock
    private ITrainingRepository trainingRepository;
    @Mock
    private ITraineeRepository traineeRepository;
    @Mock
    private ITrainerRepository trainerRepository;
    @Mock
    private ITrainingTypeRepository trainingTypeRepository;

    private TrainingService service;
    private final CreateTrainingRequest request =
            new CreateTrainingRequest("John.Smith", "Ana.Torres", "Morning Yoga", LocalDate.of(2026, 12, 1), 60);

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @BeforeEach
    void setUp() {
        service = new TrainingService();
        service.setTrainingRepository(trainingRepository);
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
        service.setTrainingTypeRepository(trainingTypeRepository);
        service.setMetrics(new GymMetrics(registry));
    }

    @Test
    void createTraining_allReferencesExist_usesTrainerSpecializationAsType() {
        Trainee trainee = new Trainee();
        Trainer trainer = new Trainer();
        TrainingType yoga = new TrainingType("Yoga");
        trainer.setSpecialization(yoga);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(trainer));
        when(trainingRepository.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        Training created = service.createTraining(request);

        assertThat(created.getTrainee()).isSameAs(trainee);
        assertThat(created.getTrainer()).isSameAs(trainer);
        assertThat(created.getTrainingType()).isSameAs(yoga);
        assertThat(created.getTrainingName()).isEqualTo("Morning Yoga");
        assertThat(created.getTrainingDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(created.getTrainingDuration()).isEqualTo(60);
        assertThat(registry.counter("gym.trainings.created").count()).isEqualTo(1.0);
    }

    @Test
    void createTraining_unknownTrainee_throwsAndDoesNotSave() {
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTraining(request)).isInstanceOf(NoSuchElementException.class);
        assertThat(registry.counter("gym.trainings.created").count()).isZero();
        verify(trainingRepository, never()).save(any());
    }

    @Test
    void createTraining_unknownTrainer_throws() {
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(new Trainee()));
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTraining(request)).isInstanceOf(NoSuchElementException.class);
        verify(trainingRepository, never()).save(any());
    }

    @Test
    void createTraining_trainerWithoutSpecialization_throws() {
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(new Trainee()));
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(new Trainer()));

        assertThatThrownBy(() -> service.createTraining(request)).isInstanceOf(NoSuchElementException.class);
        verify(trainingRepository, never()).save(any());
    }

    @Test
    void getTrainingTypes_returnsAllOrderedById() {
        TrainingType first = new TrainingType("Fitness");
        first.setId(1L);
        TrainingType second = new TrainingType("Yoga");
        second.setId(2L);
        when(trainingTypeRepository.findAll()).thenReturn(List.of(second, first));

        assertThat(service.getTrainingTypes()).containsExactly(first, second);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTraineeTrainings_existingTrainee_queriesRepositoryWithSpecification() {
        Training training = new Training();
        when(traineeRepository.existsByUsername("John.Smith")).thenReturn(true);
        when(trainingRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(training));

        List<Training> result = service.getTraineeTrainings("John.Smith", new TraineeTrainingCriteria(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "ana", "Yoga"));

        assertThat(result).containsExactly(training);
        verify(trainingRepository).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    void getTraineeTrainings_unknownTrainee_throwsWithoutQuerying() {
        when(traineeRepository.existsByUsername("No.Existe")).thenReturn(false);

        assertThatThrownBy(() -> service.getTraineeTrainings("No.Existe", TraineeTrainingCriteria.none()))
                .isInstanceOf(NoSuchElementException.class);
        verify(trainingRepository, never()).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTrainerTrainings_existingTrainer_queriesRepositoryWithSpecification() {
        Training training = new Training();
        when(trainerRepository.existsByUsername("Ana.Torres")).thenReturn(true);
        when(trainingRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(training));

        assertThat(service.getTrainerTrainings("Ana.Torres", new TrainerTrainingCriteria(null, null, "john"))).containsExactly(training);
    }

    @Test
    void getTrainerTrainings_unknownTrainer_throws() {
        when(trainerRepository.existsByUsername("No.Existe")).thenReturn(false);

        assertThatThrownBy(() -> service.getTrainerTrainings("No.Existe", TrainerTrainingCriteria.none()))
                .isInstanceOf(NoSuchElementException.class);
    }
}
