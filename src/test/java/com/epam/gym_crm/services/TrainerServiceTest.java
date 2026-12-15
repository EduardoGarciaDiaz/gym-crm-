package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.CreateUserResponseDTO;
import com.epam.gym_crm.dtos.TrainerDTO;
import com.epam.gym_crm.dtos.UpdateTrainerRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.TrainingType;
import com.epam.gym_crm.exceptions.StateConflictException;
import com.epam.gym_crm.mappers.TrainerMapper;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
import com.epam.gym_crm.repositories.ITrainingTypeRepository;
import com.epam.gym_crm.repositories.IUserRepository;
import com.epam.gym_crm.utils.CredentialsGenerator;
import com.epam.gym_crm.metrics.GymMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock
    private ITrainerRepository trainerRepository;
    @Mock
    private ITraineeRepository traineeRepository;
    @Mock
    private IUserRepository userRepository;
    @Mock
    private ITrainingTypeRepository trainingTypeRepository;
    @Mock
    private CredentialsGenerator credentialsGenerator;
    @Mock
    private TrainerMapper trainerMapper;

    private TrainerService service;

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @BeforeEach
    void setUp() {
        service = new TrainerService();
        service.setTrainerRepository(trainerRepository);
        service.setTraineeRepository(traineeRepository);
        service.setUserRepository(userRepository);
        service.setTrainingTypeRepository(trainingTypeRepository);
        service.setCredentialsGenerator(credentialsGenerator);
        service.setTrainerMapper(trainerMapper);
        service.setMetrics(new GymMetrics(registry));
        service.setPasswordEncoder(encoder);
    }

    private TrainerDTO dto(String specialization) {
        TrainerDTO dto = new TrainerDTO();
        dto.setFirstName("Ana");
        dto.setLastName("Torres");
        dto.setSpecialization(specialization);
        return dto;
    }

    private Trainer trainer(String username, String password, boolean active) {
        Trainer t = new Trainer();
        t.setUsername(username);
        t.setPassword(password);
        t.setIsActive(active);
        return t;
    }

    @Test
    void createTrainer_validType_setsTypeCredentialsAndActive() {
        TrainerDTO dto = dto("Yoga");
        TrainingType yoga = new TrainingType("Yoga");
        when(credentialsGenerator.generateUsername(any(), any(), any())).thenReturn("Ana.Torres");
        when(trainingTypeRepository.findByNameIgnoreCase("Yoga")).thenReturn(Optional.of(yoga));
        when(trainerMapper.dtoToTrainer(dto)).thenReturn(new Trainer());
        when(credentialsGenerator.generatePassword()).thenReturn("abcde12345");
        when(trainerRepository.save(any(Trainer.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateUserResponseDTO response = service.createTrainer(dto);

        ArgumentCaptor<Trainer> saved = ArgumentCaptor.forClass(Trainer.class);
        verify(trainerRepository).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("Ana.Torres");
        assertThat(saved.getValue().getPassword()).isNotEqualTo("abcde12345");
        assertThat(encoder.matches("abcde12345", saved.getValue().getPassword())).isTrue();
        assertThat(saved.getValue().getIsActive()).isTrue();
        assertThat(saved.getValue().getSpecialization()).isSameAs(yoga);
        assertThat(response).isEqualTo(new CreateUserResponseDTO("Ana.Torres", "abcde12345"));
        assertThat(registry.counter("gym.users.registered", "type", "trainer").count()).isEqualTo(1.0);
    }

    @Test
    void createTrainer_unknownType_throwsAndDoesNotSave() {
        when(credentialsGenerator.generateUsername(any(), any(), any())).thenReturn("Ana.Torres");
        when(trainingTypeRepository.findByNameIgnoreCase("Nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTrainer(dto("Nope")))
                .isInstanceOf(NoSuchElementException.class);
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void updateTrainer_existing_appliesRequestAndKeepsSpecialization() {
        TrainingType yoga = new TrainingType("Yoga");
        Trainer existing = trainer("Ana.Torres", "pw", true);
        existing.setSpecialization(yoga);
        UpdateTrainerRequest request = new UpdateTrainerRequest("Ana", "Torres", false);
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(existing));
        when(trainerRepository.save(existing)).thenReturn(existing);

        Trainer updated = service.updateTrainer("Ana.Torres", request);

        assertThat(updated).isSameAs(existing);
        assertThat(updated.getSpecialization()).isSameAs(yoga);
        verify(trainerMapper).updateTrainerFromRequest(request, existing);
        verifyNoInteractions(trainingTypeRepository);
    }

    @Test
    void updateTrainer_unknownUsername_throws() {
        when(trainerRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTrainer("No.Existe", new UpdateTrainerRequest("A", "B", true)))
                .isInstanceOf(NoSuchElementException.class);
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void getTraineesOfTrainer_existingTrainer_returnsRepositoryResult() {
        Trainee john = new Trainee();
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(trainer("Ana.Torres", "pw", true)));
        when(traineeRepository.findTraineesOfTrainer("Ana.Torres")).thenReturn(List.of(john));

        assertThat(service.getTraineesOfTrainer("Ana.Torres")).containsExactly(john);
    }

    @Test
    void getTraineesOfTrainer_unknownTrainer_throws() {
        when(trainerRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTraineesOfTrainer("No.Existe"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void getTrainerByUsername_delegatesToRepository() {
        Trainer t = trainer("Ana.Torres", "pw", true);
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        assertThat(service.getTrainerByUsername("Ana.Torres")).containsSame(t);
    }

    @Test
    void changePassword_correctOld_changes() {
        Trainer t = trainer("Ana.Torres", encoder.encode("old"), true);
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        assertThat(service.changePassword("Ana.Torres", "old", "new")).isTrue();
        assertThat(encoder.matches("new", t.getPassword())).isTrue();
    }

    @Test
    void changePassword_wrongOld_returnsFalse() {
        Trainer t = trainer("Ana.Torres", encoder.encode("old"), true);
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        assertThat(service.changePassword("Ana.Torres", "bad", "new")).isFalse();
        assertThat(encoder.matches("old", t.getPassword())).isTrue();
    }

    @Test
    void setActive_differentState_changesIt() {
        Trainer t = trainer("Ana.Torres", "pw", false);
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        service.setActive("Ana.Torres", true);

        assertThat(t.getIsActive()).isTrue();
    }

    @Test
    void setActive_sameState_throwsConflictAndKeepsState() {
        Trainer t = trainer("Ana.Torres", "pw", false);
        when(trainerRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.setActive("Ana.Torres", false))
                .isInstanceOf(StateConflictException.class)
                .hasMessageContaining("already inactive");
        assertThat(t.getIsActive()).isFalse();
    }

    @Test
    void setActive_unknownUser_throws() {
        when(trainerRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setActive("No.Existe", true)).isInstanceOf(NoSuchElementException.class);
    }
}
