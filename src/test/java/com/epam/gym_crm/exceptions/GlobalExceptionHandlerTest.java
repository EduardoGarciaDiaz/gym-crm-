package com.epam.gym_crm.exceptions;

import com.epam.gym_crm.dtos.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.NoSuchElementException;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void authenticationException_is401WithChallengeHeader() {
        ResponseEntity<ErrorResponse> response =
                handler.handleAuthentication(new AuthenticationException("Invalid username or password"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getHeaders().getFirst("WWW-Authenticate")).startsWith("Bearer");
        assertThat(response.getBody().status()).isEqualTo(401);
        assertThat(response.getBody().message()).isEqualTo("Invalid username or password");
    }

    @Test
    void securityException_is403() {
        ResponseEntity<ErrorResponse> response = handler.handleForbidden(new SecurityException("nope"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().message()).isEqualTo("nope");
    }

    @Test
    void noSuchElementException_is404() {
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(new NoSuchElementException("Trainee not found: x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().message()).isEqualTo("Trainee not found: x");
    }

    @Test
    void constraintViolation_is400() {
        ResponseEntity<ErrorResponse> response =
                handler.handleConstraintViolation(new ConstraintViolationException("bad", Set.of()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("Validation failed");
    }

    @Test
    void illegalArgument_is400WithoutLeakingInternalMessage() {
        ResponseEntity<ErrorResponse> response = handler.handleBadRequest(new IllegalArgumentException("internal detail"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).doesNotContain("internal detail");
    }

    @Test
    void unexpectedException_is500WithGenericMessage() {
        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(new RuntimeException("db password leaked"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).isEqualTo("Internal server error");
    }

    @Test
    void stateConflict_is409() {
        ResponseEntity<ErrorResponse> response =
                handler.handleStateConflict(new StateConflictException("Trainee John.Smith is already active"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().message()).isEqualTo("Trainee John.Smith is already active");
    }

    @Test
    void dataIntegrityViolation_is409WithoutLeakingSql() {
        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrity(new DataIntegrityViolationException("duplicate key value violates users_username_key"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().message()).doesNotContain("users_username_key");
    }

    @Test
    void missingRequestParameter_is400NamingTheParameter() {
        ResponseEntity<ErrorResponse> response = handler.handleMissingParameter(
                new MissingServletRequestParameterException("password", "String"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).contains("password");
    }

    @Test
    void accountLocked_is429WithRetryAfterHeader() {
        ResponseEntity<ErrorResponse> response = handler.handleAccountLocked(new AccountLockedException(240));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("240");
        assertThat(response.getBody().status()).isEqualTo(429);
        assertThat(response.getBody().message()).contains("240 seconds");
    }
}
