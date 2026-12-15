package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ChangePasswordRequest;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.dtos.TokenResponse;
import com.epam.gym_crm.exceptions.AccountLockedException;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.facade.GymFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private GymFacade facade;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController();
        controller.setGymFacade(facade);
    }

    @Test
    void login_validCredentials_returns200WithToken() {
        TokenResponse token = new TokenResponse("jwt", "Bearer", 1800);
        when(facade.login(new Credentials("John.Smith", "pw"))).thenReturn(token);

        ResponseEntity<TokenResponse> response = controller.login("John.Smith", "pw");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(token);
    }

    @Test
    void loginWithBody_validCredentials_returns200WithToken() {
        TokenResponse token = new TokenResponse("jwt", "Bearer", 1800);
        Credentials credentials = new Credentials("John.Smith", "pw");
        when(facade.login(credentials)).thenReturn(token);

        ResponseEntity<TokenResponse> response = controller.loginWithBody(credentials);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(token);
    }

    @Test
    void login_blockedUser_propagatesAccountLockedException() {
        when(facade.login(new Credentials("John.Smith", "pw"))).thenThrow(new AccountLockedException(300));

        assertThatThrownBy(() -> controller.login("John.Smith", "pw")).isInstanceOf(AccountLockedException.class);
    }

    @Test
    void login_invalidCredentials_propagatesAuthenticationException() {
        when(facade.login(new Credentials("John.Smith", "bad")))
                .thenThrow(new AuthenticationException("Invalid username or password"));

        assertThatThrownBy(() -> controller.login("John.Smith", "bad")).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void changePassword_delegatesAndReturns200() {
        ChangePasswordRequest request = new ChangePasswordRequest("John.Smith", "old", "new");

        assertThat(controller.changePassword(request).getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(facade).changePassword("John.Smith", "old", "new");
    }

    @Test
    void changePassword_wrongOldPassword_propagatesAuthenticationException() {
        doThrow(new AuthenticationException("Invalid username or password"))
                .when(facade).changePassword("John.Smith", "bad", "new");

        assertThatThrownBy(() -> controller.changePassword(new ChangePasswordRequest("John.Smith", "bad", "new")))
                .isInstanceOf(AuthenticationException.class);
    }
}
