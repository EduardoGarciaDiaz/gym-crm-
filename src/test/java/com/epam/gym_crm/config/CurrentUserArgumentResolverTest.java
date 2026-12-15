package com.epam.gym_crm.config;

import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.security.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserArgumentResolverTest {

    private final CurrentUserArgumentResolver resolver = new CurrentUserArgumentResolver();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @SuppressWarnings("unused")
    void sample(CurrentUser user, String other) {
    }

    private MethodParameter parameter(int index) throws NoSuchMethodException {
        Method method = getClass().getDeclaredMethod("sample", CurrentUser.class, String.class);
        return new MethodParameter(method, index);
    }

    @Test
    void supportsOnlyCurrentUserParameters() throws Exception {
        assertThat(resolver.supportsParameter(parameter(0))).isTrue();
        assertThat(resolver.supportsParameter(parameter(1))).isFalse();
    }

    @Test
    void authenticatedTrainee_isResolvedFromTheSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "John.Smith", null, List.of(new SimpleGrantedAuthority("ROLE_TRAINEE"))));

        Object resolved = resolver.resolveArgument(null, null, null, null);

        assertThat(resolved).isEqualTo(new CurrentUser("John.Smith", Role.TRAINEE));
    }

    @Test
    void authenticatedTrainer_isResolvedWithTrainerRole() {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "Ana.Torres", null, List.of(new SimpleGrantedAuthority("ROLE_TRAINER"))));

        assertThat(resolver.resolveArgument(null, null, null, null))
                .isEqualTo(new CurrentUser("Ana.Torres", Role.TRAINER));
    }

    @Test
    void noAuthentication_throwsAuthenticationException() {
        assertThatThrownBy(() -> resolver.resolveArgument(null, null, null, null))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void anonymousUser_throwsAuthenticationException() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThatThrownBy(() -> resolver.resolveArgument(null, null, null, null))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void authenticatedWithoutKnownRole_throwsAuthenticationException() {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "Someone", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        assertThatThrownBy(() -> resolver.resolveArgument(null, null, null, null))
                .isInstanceOf(AuthenticationException.class);
    }
}
