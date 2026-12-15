package com.epam.gym_crm.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/**
 * Parte del logout de Spring Security: revoca el token que llega en {@code Authorization: Bearer ...}.
 * El filtro de logout corre antes de que se autentique la petición, por eso el token se lee y valida aquí.
 * Si no hay token o ya no es válido no hay nada que revocar y el logout termina igual (es idempotente).
 */
@Component
public class JwtLogoutHandler implements LogoutHandler {

    private static final Logger log = LoggerFactory.getLogger(JwtLogoutHandler.class);
    private static final String BEARER = "Bearer ";

    private final JwtDecoder jwtDecoder;
    private final TokenDenylist denylist;

    public JwtLogoutHandler(JwtDecoder jwtDecoder, TokenDenylist denylist) {
        this.jwtDecoder = jwtDecoder;
        this.denylist = denylist;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            log.debug("Logout without bearer token: nothing to revoke");
            return;
        }
        try {
            Jwt jwt = jwtDecoder.decode(header.substring(BEARER.length()).trim());
            denylist.revoke(jwt.getId(), jwt.getExpiresAt());
            log.info("User {} logged out, token {} revoked", jwt.getSubject(), jwt.getId());
        } catch (JwtException ex) {
            log.debug("Logout with an invalid or expired token: nothing to revoke");
        }
    }
}
