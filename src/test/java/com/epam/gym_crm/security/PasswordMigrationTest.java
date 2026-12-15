package com.epam.gym_crm.security;

import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.repositories.IUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordMigrationTest {

    @Mock
    private IUserRepository userRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private Trainee trainee(String password) {
        Trainee t = new Trainee();
        t.setUsername("John.Smith");
        t.setPassword(password);
        return t;
    }

    @Test
    void plaintextPasswords_getHashed_andStillMatch() {
        Trainee plain = trainee("abcde12345");
        Trainer trainer = new Trainer();
        trainer.setPassword("Zyxwv98765");
        when(userRepository.findAll()).thenReturn(List.of(plain, trainer));

        new PasswordMigration(userRepository, encoder).run(null);

        assertThat(plain.getPassword()).startsWith("$2").isNotEqualTo("abcde12345");
        assertThat(encoder.matches("abcde12345", plain.getPassword())).isTrue();
        assertThat(encoder.matches("Zyxwv98765", trainer.getPassword())).isTrue();
    }

    @Test
    void alreadyHashedPasswords_areLeftAlone() {
        String hash = encoder.encode("abcde12345");
        Trainee hashed = trainee(hash);
        when(userRepository.findAll()).thenReturn(List.of(hashed));

        new PasswordMigration(userRepository, encoder).run(null);

        assertThat(hashed.getPassword()).isEqualTo(hash);
    }

    @Test
    void runningTwice_doesNotHashTheHashAgain() {
        Trainee plain = trainee("abcde12345");
        when(userRepository.findAll()).thenReturn(List.of(plain));
        PasswordMigration migration = new PasswordMigration(userRepository, encoder);

        migration.run(null);
        String afterFirstRun = plain.getPassword();
        migration.run(null);

        assertThat(plain.getPassword()).isEqualTo(afterFirstRun);
        assertThat(encoder.matches("abcde12345", plain.getPassword())).isTrue();
    }
}
