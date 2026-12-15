package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.CreateUserResponseDTO;
import com.epam.gym_crm.dtos.TraineeDTO;
import com.epam.gym_crm.dtos.UpdateTraineeRequest;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.exceptions.StateConflictException;
import com.epam.gym_crm.mappers.TraineeMapper;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.ITrainerRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    @Mock
    private ITraineeRepository traineeRepository;
    @Mock
    private ITrainerRepository trainerRepository;
    @Mock
    private IUserRepository userRepository;
    @Mock
    private CredentialsGenerator credentialsGenerator;
    @Mock
    private TraineeMapper traineeMapper;

    private TraineeService service;

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @BeforeEach
    void setUp() {
        service = new TraineeService();
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
        service.setUserRepository(userRepository);
        service.setCredentialsGenerator(credentialsGenerator);
        service.setTraineeMapper(traineeMapper);
        service.setMetrics(new GymMetrics(registry));
        service.setPasswordEncoder(encoder);
    }

    private Trainee trainee(String username, String password, boolean active) {
        Trainee t = new Trainee();
        t.setUsername(username);
        t.setPassword(password);
        t.setIsActive(active);
        return t;
    }

    @Test
    void createTrainee_setsGeneratedCredentialsAndActive_andSaves() {
        TraineeDTO dto = new TraineeDTO();
        dto.setFirstName("John");
        dto.setLastName("Smith");
        when(credentialsGenerator.generateUsername(any(), any(), any())).thenReturn("John.Smith");
        when(credentialsGenerator.generatePassword()).thenReturn("abcde12345");
        when(traineeMapper.dtoToTrainee(dto)).thenReturn(new Trainee());
        when(traineeRepository.save(any(Trainee.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateUserResponseDTO response = service.createTrainee(dto);

        ArgumentCaptor<Trainee> saved = ArgumentCaptor.forClass(Trainee.class);
        verify(traineeRepository).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("John.Smith");
        assertThat(saved.getValue().getPassword()).isNotEqualTo("abcde12345");
        assertThat(encoder.matches("abcde12345", saved.getValue().getPassword())).isTrue();
        assertThat(saved.getValue().getIsActive()).isTrue();
        assertThat(response).isEqualTo(new CreateUserResponseDTO("John.Smith", "abcde12345"));
        assertThat(registry.counter("gym.users.registered", "type", "trainee").count()).isEqualTo(1.0);
    }

    @Test
    void deleteTraineeByUsername_found_returnsTrue() {
        when(traineeRepository.deleteByUsername("John.Smith")).thenReturn(1L);

        assertThat(service.deleteTraineeByUsername("John.Smith")).isTrue();
    }

    @Test
    void deleteTraineeByUsername_notFound_returnsFalse() {
        when(traineeRepository.deleteByUsername("No.Existe")).thenReturn(0L);

        assertThat(service.deleteTraineeByUsername("No.Existe")).isFalse();
    }

    @Test
    void updateTrainee_existing_appliesDtoAndSaves() {
        Trainee existing = trainee("John.Smith", "pw", true);
        UpdateTraineeRequest request = new UpdateTraineeRequest("John", "Smith", null, null, false);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeRepository.save(existing)).thenReturn(existing);

        Trainee updated = service.updateTrainee("John.Smith", request);

        assertThat(updated).isSameAs(existing);
        verify(traineeMapper).updateTraineeFromRequest(request, existing);
    }

    @Test
    void updateTrainee_unknownUsername_throwsNoSuchElement() {
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTrainee("No.Existe", new UpdateTraineeRequest("A", "B", null, null, true)))
                .isInstanceOf(NoSuchElementException.class);
        verify(traineeRepository, never()).save(any());
    }

    @Test
    void getTraineeByUsername_delegatesToRepository() {
        Trainee t = trainee("John.Smith", "pw", true);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThat(service.getTraineeByUsername("John.Smith")).containsSame(t);
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());
        assertThat(service.getTraineeByUsername("No.Existe")).isEmpty();
    }

    @Test
    void changePassword_correctOld_changesAndReturnsTrue() {
        Trainee t = trainee("John.Smith", encoder.encode("old"), true);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThat(service.changePassword("John.Smith", "old", "new")).isTrue();
        assertThat(encoder.matches("new", t.getPassword())).isTrue();
    }

    @Test
    void changePassword_wrongOld_keepsPasswordAndReturnsFalse() {
        Trainee t = trainee("John.Smith", encoder.encode("old"), true);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThat(service.changePassword("John.Smith", "bad", "new")).isFalse();
        assertThat(encoder.matches("old", t.getPassword())).isTrue();
    }

    @Test
    void changePassword_unknownUser_throwsNoSuchElement() {
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changePassword("No.Existe", "a", "b"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void setActive_differentState_changesIt() {
        Trainee t = trainee("John.Smith", "pw", true);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));

        service.setActive("John.Smith", false);

        assertThat(t.getIsActive()).isFalse();
    }

    @Test
    void setActive_sameState_throwsConflictAndKeepsState() {
        Trainee t = trainee("John.Smith", "pw", true);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.setActive("John.Smith", true))
                .isInstanceOf(StateConflictException.class)
                .hasMessageContaining("already active");
        assertThat(t.getIsActive()).isTrue();
    }

    @Test
    void setActive_unknownUser_throwsNoSuchElement() {
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setActive("No.Existe", true)).isInstanceOf(NoSuchElementException.class);
    }

    private Trainer trainer(String username) {
        Trainer t = new Trainer();
        t.setUsername(username);
        return t;
    }

    @Test
    void getUnassignedTrainers_existingTrainee_returnsRepositoryResult() {
        Trainer ana = trainer("Ana.Torres");
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(trainee("John.Smith", "pw", true)));
        when(trainerRepository.findActiveNotAssignedToTrainee("John.Smith")).thenReturn(List.of(ana));

        assertThat(service.getUnassignedTrainers("John.Smith")).containsExactly(ana);
    }

    @Test
    void getUnassignedTrainers_unknownTrainee_throws() {
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUnassignedTrainers("No.Existe"))
                .isInstanceOf(NoSuchElementException.class);
        verify(trainerRepository, never()).findActiveNotAssignedToTrainee(any());
    }


    @Test
    void getTrainersOfTrainee_existingTrainee_returnsRepositoryResult() {
        Trainer ana = trainer("Ana.Torres");
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(trainee("John.Smith", "pw", true)));
        when(trainerRepository.findTrainersOfTrainee("John.Smith")).thenReturn(List.of(ana));

        assertThat(service.getTrainersOfTrainee("John.Smith")).containsExactly(ana);
    }

    @Test
    void getTrainersOfTrainee_unknownTrainee_throws() {
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTrainersOfTrainee("No.Existe"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void updateTrainers_allExist_replacesAssignedTrainers() {
        Trainee t = trainee("John.Smith", "pw", true);
        t.getTrainers().add(trainer("Old.Trainer"));
        Trainer ana = trainer("Ana.Torres");
        Trainer luis = trainer("Luis.Perez");
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));
        when(trainerRepository.findByUsernameIn(any())).thenReturn(List.of(luis, ana));

        List<Trainer> result = service.updateTrainers("John.Smith", List.of("Ana.Torres", "Luis.Perez", "Ana.Torres"));

        assertThat(result).containsExactly(ana, luis);
        assertThat(t.getTrainers()).containsExactlyInAnyOrder(ana, luis);
    }

    @Test
    void updateTrainers_emptyList_clearsAssignmentsWithoutQueryingTrainers() {
        Trainee t = trainee("John.Smith", "pw", true);
        t.getTrainers().add(trainer("Old.Trainer"));
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));

        assertThat(service.updateTrainers("John.Smith", List.of())).isEmpty();
        assertThat(t.getTrainers()).isEmpty();
        verify(trainerRepository, never()).findByUsernameIn(any());
    }

    @Test
    void updateTrainers_someTrainerMissing_throwsAndKeepsPreviousList() {
        Trainee t = trainee("John.Smith", "pw", true);
        Trainer old = trainer("Old.Trainer");
        t.getTrainers().add(old);
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(t));
        when(trainerRepository.findByUsernameIn(any())).thenReturn(List.of(trainer("Ana.Torres")));

        assertThatThrownBy(() -> service.updateTrainers("John.Smith", List.of("Ana.Torres", "No.Existe")))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No.Existe");
        assertThat(t.getTrainers()).containsExactly(old);
    }

    @Test
    void updateTrainers_unknownTrainee_throws() {
        when(traineeRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTrainers("No.Existe", List.of("Ana.Torres")))
                .isInstanceOf(NoSuchElementException.class);
    }
}
