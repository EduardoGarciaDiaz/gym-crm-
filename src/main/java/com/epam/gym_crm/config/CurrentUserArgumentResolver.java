package com.epam.gym_crm.config;

import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.security.CurrentUser;
import com.epam.gym_crm.security.Role;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Rellena los parámetros {@link CurrentUser} de los controllers con el usuario que Spring Security
 * autenticó a partir del JWT. El token ya lo validó el filtro de seguridad; aquí solo se lee el resultado.
 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return CurrentUser.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationException("Authentication required");
        }
        Role role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(Role::fromAuthority)
                .flatMap(java.util.Optional::stream)
                .findFirst()
                .orElseThrow(() -> new AuthenticationException("Authentication required"));
        return new CurrentUser(authentication.getName(), role);
    }
}
