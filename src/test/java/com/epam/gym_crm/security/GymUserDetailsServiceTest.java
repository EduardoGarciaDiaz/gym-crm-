package com.epam.gym_crm.security;

import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.IUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymUserDetailsServiceTest {

    @Mock
    private IUserRepository userRepository;
    @Mock
    private ITraineeRepository traineeRepository;
    @InjectMocks
    private GymUserDetailsService service;

    @Test
    void trainee_getsTraineeRoleAndStoredHash() {
        Trainee trainee = new Trainee();
        trainee.setUsername("John.Smith");
        trainee.setPassword("$2a$10$hash");
        when(userRepository.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(traineeRepository.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));

        UserDetails details = service.loadUserByUsername("John.Smith");

        assertThat(details.getUsername()).isEqualTo("John.Smith");
        assertThat(details.getPassword()).isEqualTo("$2a$10$hash");
        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_TRAINEE");
    }

    @Test
    void trainer_getsTrainerRole() {
        Trainer trainer = new Trainer();
        trainer.setUsername("Ana.Torres");
        trainer.setPassword("$2a$10$hash");
        when(userRepository.findByUsername("Ana.Torres")).thenReturn(Optional.of(trainer));
        when(traineeRepository.findByUsername("Ana.Torres")).thenReturn(Optional.empty());

        UserDetails details = service.loadUserByUsername("Ana.Torres");

        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_TRAINER");
    }

    @Test
    void unknownUser_throwsUsernameNotFound() {
        when(userRepository.findByUsername("No.Existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("No.Existe")).isInstanceOf(UsernameNotFoundException.class);
    }
}
