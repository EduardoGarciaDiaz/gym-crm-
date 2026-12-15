package com.epam.gym_crm.security;

import com.epam.gym_crm.exceptions.AccountLockedException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTest {

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service = new LoginAttemptService(clock, 3, 5);

    private void fail(String username, int times) {
        for (int i = 0; i < times; i++) {
            service.recordFailure(username);
        }
    }

    @Test
    void withoutFailures_nothingIsBlocked() {
        assertThatCode(() -> service.checkNotBlocked("John.Smith")).doesNotThrowAnyException();
    }

    @Test
    void twoFailures_doNotBlock() {
        fail("John.Smith", 2);

        assertThatCode(() -> service.checkNotBlocked("John.Smith")).doesNotThrowAnyException();
    }

    @Test
    void threeFailures_blockForFiveMinutes() {
        fail("John.Smith", 3);

        assertThatThrownBy(() -> service.checkNotBlocked("John.Smith"))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getRetryAfterSeconds()).isEqualTo(300));
    }

    @Test
    void blockCountsDown_asTimePasses() {
        fail("John.Smith", 3);
        clock.advance(Duration.ofMinutes(2));

        assertThatThrownBy(() -> service.checkNotBlocked("John.Smith"))
                .isInstanceOfSatisfying(AccountLockedException.class,
                        ex -> assertThat(ex.getRetryAfterSeconds()).isEqualTo(180));
    }

    @Test
    void stillBlockedJustBeforeFiveMinutes_freeAfterwards() {
        fail("John.Smith", 3);

        clock.advance(Duration.ofMinutes(5).minusSeconds(1));
        assertThatThrownBy(() -> service.checkNotBlocked("John.Smith")).isInstanceOf(AccountLockedException.class);

        clock.advance(Duration.ofSeconds(1));
        assertThatCode(() -> service.checkNotBlocked("John.Smith")).doesNotThrowAnyException();
    }

    @Test
    void afterTheBlockExpires_theCounterStartsOver() {
        fail("John.Smith", 3);
        clock.advance(Duration.ofMinutes(5));
        service.checkNotBlocked("John.Smith");

        fail("John.Smith", 2);

        assertThatCode(() -> service.checkNotBlocked("John.Smith")).doesNotThrowAnyException();
    }

    @Test
    void successfulLogin_resetsTheCounter() {
        fail("John.Smith", 2);
        service.recordSuccess("John.Smith");
        fail("John.Smith", 2);

        assertThatCode(() -> service.checkNotBlocked("John.Smith")).doesNotThrowAnyException();
    }

    @Test
    void oldFailures_expireAndDoNotAddUp() {
        fail("John.Smith", 2);
        clock.advance(Duration.ofMinutes(6));
        service.recordFailure("John.Smith");

        assertThatCode(() -> service.checkNotBlocked("John.Smith")).doesNotThrowAnyException();
    }

    @Test
    void blockingOneUser_doesNotAffectOthers() {
        fail("John.Smith", 3);

        assertThatCode(() -> service.checkNotBlocked("Ana.Torres")).doesNotThrowAnyException();
    }

    @Test
    void unknownUsernames_areCountedToo_soNoOneCanTellWhichUsersExist() {
        fail("No.Existe", 3);

        assertThatThrownBy(() -> service.checkNotBlocked("No.Existe")).isInstanceOf(AccountLockedException.class);
    }
}
