package com.epam.gym_crm.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserTest {

    @Test
    void trainee_passesTraineeCheckOnly() {
        CurrentUser user = new CurrentUser("John.Smith", Role.TRAINEE);

        assertThatCode(user::requireTrainee).doesNotThrowAnyException();
        assertThatThrownBy(user::requireTrainer).isInstanceOf(SecurityException.class);
    }

    @Test
    void trainer_passesTrainerCheckOnly() {
        CurrentUser user = new CurrentUser("Ana.Torres", Role.TRAINER);

        assertThatCode(user::requireTrainer).doesNotThrowAnyException();
        assertThatThrownBy(user::requireTrainee).isInstanceOf(SecurityException.class);
    }

    @Test
    void role_convertsToAndFromAuthority() {
        assertThat(Role.TRAINEE.authority()).isEqualTo("ROLE_TRAINEE");
        assertThat(Role.fromAuthority("ROLE_TRAINER")).contains(Role.TRAINER);
        assertThat(Role.fromAuthority("ROLE_ADMIN")).isEmpty();
        assertThat(Role.fromAuthority("TRAINEE")).isEmpty();
        assertThat(Role.fromAuthority(null)).isEmpty();
    }
}
