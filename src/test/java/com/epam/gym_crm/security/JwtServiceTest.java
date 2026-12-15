package com.epam.gym_crm.security;

import com.epam.gym_crm.dtos.TokenResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Prueba de ida y vuelta: lo que emite JwtService lo valida el JwtDecoder real de SecurityConfig. */
class JwtServiceTest {

    private static final String SECRET = "test-secret-with-at-least-32-bytes-0123456789";

    private final SecurityConfig config = new SecurityConfig();
    // reloj real: el decoder valida la caducidad contra la hora actual
    private final Clock clock = Clock.systemUTC();
    private TokenDenylist denylist;
    private JwtService jwtService;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        denylist = new TokenDenylist(clock);
        jwtService = new JwtService(config.jwtEncoder(SECRET), clock, 30);
        decoder = config.jwtDecoder(SECRET, denylist);
    }

    @Test
    void issuedToken_carriesSubjectRoleAndExpiry() {
        TokenResponse response = jwtService.issue("John.Smith", Role.TRAINEE);
        Jwt jwt = decoder.decode(response.accessToken());

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(1800);
        assertThat(jwt.getSubject()).isEqualTo("John.Smith");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("TRAINEE");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(jwt.getExpiresAt()).isEqualTo(jwt.getIssuedAt().plus(Duration.ofMinutes(30)));
    }

    @Test
    void everyTokenHasItsOwnId() {
        Jwt first = decoder.decode(jwtService.issue("John.Smith", Role.TRAINEE).accessToken());
        Jwt second = decoder.decode(jwtService.issue("John.Smith", Role.TRAINEE).accessToken());

        assertThat(first.getId()).isNotEqualTo(second.getId());
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        JwtService other = new JwtService(config.jwtEncoder("another-secret-with-at-least-32-bytes-999999"), clock, 30);
        String forged = other.issue("John.Smith", Role.TRAINEE).accessToken();

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtService.issue("John.Smith", Role.TRAINEE).accessToken();
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThatThrownBy(() -> decoder.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void garbage_isRejected() {
        assertThatThrownBy(() -> decoder.decode("not-a-jwt")).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredToken_isRejected() {
        Clock anHourAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneOffset.UTC);
        JwtService shortLived = new JwtService(config.jwtEncoder(SECRET), anHourAgo, 1);
        String token = shortLived.issue("John.Smith", Role.TRAINEE).accessToken();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void revokedToken_isRejected() {
        String token = jwtService.issue("John.Smith", Role.TRAINEE).accessToken();
        Jwt jwt = decoder.decode(token);

        denylist.revoke(jwt.getId(), jwt.getExpiresAt());

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("revoked");
    }

    @Test
    void secretShorterThan32Bytes_isRefused() {
        assertThatThrownBy(() -> config.jwtEncoder("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
        assertThatThrownBy(() -> config.jwtDecoder(null, denylist)).isInstanceOf(IllegalStateException.class);
    }
}
