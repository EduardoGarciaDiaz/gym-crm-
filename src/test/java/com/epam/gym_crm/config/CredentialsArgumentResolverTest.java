package com.epam.gym_crm.config;

import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.exceptions.AuthenticationException;
import org.junit.jupiter.api.Test;
import org.springframework.web.context.request.NativeWebRequest;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CredentialsArgumentResolverTest {

    private final CredentialsArgumentResolver resolver = new CredentialsArgumentResolver();

    private static String basic(String userAndPassword) {
        return "Basic " + Base64.getEncoder().encodeToString(userAndPassword.getBytes(StandardCharsets.UTF_8));
    }

    private Object resolve(String authorizationHeader) {
        NativeWebRequest request = mock(NativeWebRequest.class);
        when(request.getHeader("Authorization")).thenReturn(authorizationHeader);
        return resolver.resolveArgument(null, null, request, null);
    }

    @Test
    void validBasicHeader_returnsCredentials() {
        assertThat(resolve(basic("John.Smith:secret12345"))).isEqualTo(new Credentials("John.Smith", "secret12345"));
    }

    @Test
    void passwordContainingColon_isKeptWhole() {
        assertThat(resolve(basic("John.Smith:pa:ss"))).isEqualTo(new Credentials("John.Smith", "pa:ss"));
    }

    @Test
    void schemeIsCaseInsensitive() {
        assertThat(resolve("basic " + Base64.getEncoder().encodeToString("a:b".getBytes(StandardCharsets.UTF_8))))
                .isEqualTo(new Credentials("a", "b"));
    }

    @Test
    void missingHeader_throwsAuthenticationException() {
        assertThatThrownBy(() -> resolve(null)).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void otherScheme_throwsAuthenticationException() {
        assertThatThrownBy(() -> resolve("Bearer abc")).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void invalidBase64_throwsAuthenticationException() {
        assertThatThrownBy(() -> resolve("Basic %%%")).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void decodedValueWithoutColonOrWithoutUsername_throwsAuthenticationException() {
        assertThatThrownBy(() -> resolve(basic("nocolon"))).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> resolve(basic(":onlypassword"))).isInstanceOf(AuthenticationException.class);
    }
}
