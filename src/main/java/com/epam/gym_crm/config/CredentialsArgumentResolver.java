package com.epam.gym_crm.config;

import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.exceptions.AuthenticationException;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Permite declarar un parámetro {@link Credentials} en un endpoint: se rellena con el header
 * {@code Authorization: Basic base64(usuario:contraseña)}. Si falta o está mal formado, lanza
 * {@link AuthenticationException} (que el handler global convierte en 401).
 */
public class CredentialsArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String BASIC_PREFIX = "Basic ";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Credentials.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String header = webRequest.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, BASIC_PREFIX, 0, BASIC_PREFIX.length())) {
            throw new AuthenticationException("Authentication required");
        }
        return parse(header.substring(BASIC_PREFIX.length()).trim());
    }

    static Credentials parse(String base64) {
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new AuthenticationException("Authentication required");
        }
        int separator = decoded.indexOf(':');
        if (separator <= 0) {
            throw new AuthenticationException("Authentication required");
        }
        return new Credentials(decoded.substring(0, separator), decoded.substring(separator + 1));
    }
}
