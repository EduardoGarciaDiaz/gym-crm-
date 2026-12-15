package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.dtos.TokenResponse;
import com.epam.gym_crm.exceptions.AccountLockedException;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.metrics.GymMetrics;
import com.epam.gym_crm.security.JwtService;
import com.epam.gym_crm.security.LoginAttemptService;
import com.epam.gym_crm.security.Role;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService();
        service.setAuthenticationManager(authenticationManager);
        service.setLoginAttemptService(new LoginAttemptService(Clock.systemUTC(), 3, 5));
        service.setJwtService(jwtService);
        service.setMetrics(new GymMetrics(registry));
    }

    private Authentication authenticated(String username, String authority) {
        return UsernamePasswordAuthenticationToken.authenticated(username, null,
                List.of(new SimpleGrantedAuthority(authority)));
    }

    private void managerRejects() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
    }

    @Test
    void verify_correctTraineeCredentials_returnsTraineeRole() {
        when(authenticationManager.authenticate(any())).thenReturn(authenticated("John.Smith", "ROLE_TRAINEE"));

        assertThat(service.verify(new Credentials("John.Smith", "secret12345"))).isEqualTo(Role.TRAINEE);
        assertThat(registry.counter("gym.auth.attempts", "role", "trainee", "result", "success").count()).isEqualTo(1.0);
    }

    @Test
    void verify_correctTrainerCredentials_returnsTrainerRole() {
        when(authenticationManager.authenticate(any())).thenReturn(authenticated("Ana.Torres", "ROLE_TRAINER"));

        assertThat(service.verify(new Credentials("Ana.Torres", "secret12345"))).isEqualTo(Role.TRAINER);
    }

    @Test
    void verify_sendsUsernameAndPasswordToTheAuthenticationManager() {
        when(authenticationManager.authenticate(any())).thenReturn(authenticated("John.Smith", "ROLE_TRAINEE"));

        service.verify(new Credentials("John.Smith", "secret12345"));

        verify(authenticationManager).authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("John.Smith", "secret12345"));
    }

    @Test
    void verify_wrongPassword_throwsGenericMessage() {
        managerRejects();

        assertThatThrownBy(() -> service.verify(new Credentials("John.Smith", "bad")))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage(AuthenticationService.INVALID_MESSAGE);
        assertThat(registry.counter("gym.auth.attempts", "role", "unknown", "result", "failure").count()).isEqualTo(1.0);
    }

    @Test
    void verify_blankOrNullCredentials_failWithoutAskingTheManager() {
        assertThatThrownBy(() -> service.verify(null)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.verify(new Credentials(" ", "x"))).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.verify(new Credentials("John.Smith", ""))).isInstanceOf(AuthenticationException.class);

        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void verify_authenticatedWithoutKnownRole_isRejected() {
        when(authenticationManager.authenticate(any())).thenReturn(authenticated("John.Smith", "ROLE_ADMIN"));

        assertThatThrownBy(() -> service.verify(new Credentials("John.Smith", "pw")))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void verify_threeFailures_blockTheUserEvenWithTheCorrectPassword() {
        managerRejects();
        Credentials wrong = new Credentials("John.Smith", "bad");
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> service.verify(wrong)).isInstanceOf(AuthenticationException.class);
        }

        assertThatThrownBy(() -> service.verify(new Credentials("John.Smith", "right")))
                .isInstanceOf(AccountLockedException.class);
        // el cuarto intento ni siquiera llega al AuthenticationManager
        verify(authenticationManager, org.mockito.Mockito.times(3)).authenticate(any());
    }

    @Test
    void verify_successResetsTheFailureCounter() {
        managerRejects();
        Credentials wrong = new Credentials("John.Smith", "bad");
        assertThatThrownBy(() -> service.verify(wrong)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.verify(wrong)).isInstanceOf(AuthenticationException.class);

        org.mockito.Mockito.reset(authenticationManager);
        when(authenticationManager.authenticate(any())).thenReturn(authenticated("John.Smith", "ROLE_TRAINEE"));
        service.verify(new Credentials("John.Smith", "right"));

        org.mockito.Mockito.reset(authenticationManager);
        managerRejects();
        assertThatThrownBy(() -> service.verify(wrong)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.verify(wrong)).isInstanceOf(AuthenticationException.class);
        // dos fallos tras el reinicio del contador: todavía no hay bloqueo
        assertThatThrownBy(() -> service.verify(wrong)).isNotInstanceOf(AccountLockedException.class);
    }

    @Test
    void login_validCredentials_returnsTheTokenForThatUserAndRole() {
        TokenResponse token = new TokenResponse("jwt", "Bearer", 1800);
        when(authenticationManager.authenticate(any())).thenReturn(authenticated("Ana.Torres", "ROLE_TRAINER"));
        when(jwtService.issue("Ana.Torres", Role.TRAINER)).thenReturn(token);

        assertThat(service.login(new Credentials("Ana.Torres", "pw"))).isSameAs(token);
    }

    @Test
    void login_invalidCredentials_issuesNoToken() {
        managerRejects();

        assertThatThrownBy(() -> service.login(new Credentials("Ana.Torres", "bad")))
                .isInstanceOf(AuthenticationException.class);
        verify(jwtService, never()).issue(any(), any());
    }

    @Test
    void issueToken_delegatesToJwtService() {
        TokenResponse token = new TokenResponse("jwt", "Bearer", 1800);
        when(jwtService.issue("John.Smith", Role.TRAINEE)).thenReturn(token);

        assertThat(service.issueToken("John.Smith", Role.TRAINEE)).isSameAs(token);
    }
}
