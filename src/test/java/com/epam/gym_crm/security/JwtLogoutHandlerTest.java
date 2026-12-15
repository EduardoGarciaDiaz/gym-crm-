package com.epam.gym_crm.security;

import org.junit.jupiter.api.BeforeEach;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class JwtLogoutHandlerTest {

    private static final String SECRET = "test-secret-with-at-least-32-bytes-0123456789";

    private final SecurityConfig config = new SecurityConfig();
    private final Clock clock = Clock.systemUTC();
    private TokenDenylist denylist;
    private JwtDecoder decoder;
    private JwtService jwtService;
    private JwtLogoutHandler handler;

    @BeforeEach
    void setUp() {
        denylist = new TokenDenylist(clock);
        decoder = config.jwtDecoder(SECRET, denylist);
        jwtService = new JwtService(config.jwtEncoder(SECRET), clock, 30);
        handler = new JwtLogoutHandler(decoder, denylist);
    }

    private MockHttpServletRequest requestWith(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/logout");
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return request;
    }

    @Test
    void logout_revokesTheTokenSoItCannotBeUsedAgain() {
        String token = jwtService.issue("John.Smith", Role.TRAINEE).accessToken();
        Jwt jwt = decoder.decode(token);

        handler.logout(requestWith("Bearer " + token), new MockHttpServletResponse(), null);

        assertThat(denylist.isRevoked(jwt.getId())).isTrue();
    }

    @Test
    void logout_doesNotRevokeOtherTokensOfTheSameUser() {
        String first = jwtService.issue("John.Smith", Role.TRAINEE).accessToken();
        String second = jwtService.issue("John.Smith", Role.TRAINEE).accessToken();

        handler.logout(requestWith("Bearer " + first), new MockHttpServletResponse(), null);

        assertThat(denylist.isRevoked(decoder.decode(second).getId())).isFalse();
    }

    @Test
    void logout_withoutHeaderOrWithGarbage_doesNothingAndDoesNotFail() {
        assertThatCode(() -> handler.logout(requestWith(null), new MockHttpServletResponse(), null))
                .doesNotThrowAnyException();
        assertThatCode(() -> handler.logout(requestWith("Basic abc"), new MockHttpServletResponse(), null))
                .doesNotThrowAnyException();
        assertThatCode(() -> handler.logout(requestWith("Bearer not-a-jwt"), new MockHttpServletResponse(), null))
                .doesNotThrowAnyException();
    }

    @Test
    void logout_twiceWithTheSameToken_isHarmless() {
        String token = jwtService.issue("John.Smith", Role.TRAINEE).accessToken();
        handler.logout(requestWith("Bearer " + token), new MockHttpServletResponse(), null);

        assertThatCode(() -> handler.logout(requestWith("Bearer " + token), new MockHttpServletResponse(), null))
                .doesNotThrowAnyException();
    }
}
