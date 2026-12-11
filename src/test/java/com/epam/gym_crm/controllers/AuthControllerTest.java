package com.epam.gym_crm.controllers;

import com.epam.gym_crm.dtos.ChangePasswordRequest;
import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.facade.GymFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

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
    void login_validCredentials_returns200() {
        assertThat(controller.login("John.Smith", "pw").getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(facade).login(new Credentials("John.Smith", "pw"));
    }

    @Test
    void login_invalidCredentials_propagatesAuthenticationException() {
        doThrow(new AuthenticationException("Invalid username or password"))
                .when(facade).login(new Credentials("John.Smith", "bad"));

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
