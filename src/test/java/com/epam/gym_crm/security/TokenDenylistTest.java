package com.epam.gym_crm.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TokenDenylistTest {

    private final MutableClock clock = new MutableClock();
    private final TokenDenylist denylist = new TokenDenylist(clock);

    @Test
    void unknownToken_isNotRevoked() {
        assertThat(denylist.isRevoked("abc")).isFalse();
        assertThat(denylist.isRevoked(null)).isFalse();
    }

    @Test
    void revokedToken_isRejectedUntilItExpires() {
        denylist.revoke("abc", clock.instant().plus(Duration.ofMinutes(30)));

        assertThat(denylist.isRevoked("abc")).isTrue();
        assertThat(denylist.isRevoked("other")).isFalse();

        clock.advance(Duration.ofMinutes(31));
        assertThat(denylist.isRevoked("abc")).isFalse();
    }

    @Test
    void revokeIgnoresIncompleteData() {
        denylist.revoke(null, clock.instant().plusSeconds(60));
        denylist.revoke("abc", null);

        assertThat(denylist.isRevoked("abc")).isFalse();
    }
}
