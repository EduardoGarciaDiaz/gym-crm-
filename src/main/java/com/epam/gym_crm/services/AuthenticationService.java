package com.epam.gym_crm.services;

import com.epam.gym_crm.dtos.Credentials;
import com.epam.gym_crm.dtos.TokenResponse;
import com.epam.gym_crm.exceptions.AuthenticationException;
import com.epam.gym_crm.metrics.GymMetrics;
import com.epam.gym_crm.security.JwtService;
import com.epam.gym_crm.security.LoginAttemptService;
import com.epam.gym_crm.security.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Login con Spring Security: comprueba usuario y contraseña con el {@link AuthenticationManager}
 * (que compara contra el hash BCrypt), aplica la protección contra fuerza bruta y emite el JWT.
 */
@Service
public class AuthenticationService {

    static final String INVALID_MESSAGE = "Invalid username or password";

    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private AuthenticationManager authenticationManager;
    private LoginAttemptService loginAttemptService;
    private JwtService jwtService;
    private GymMetrics metrics = GymMetrics.noop();

    @Autowired
    public void setAuthenticationManager(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Autowired
    public void setLoginAttemptService(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Autowired
    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Autowired
    public void setMetrics(GymMetrics metrics) {
        this.metrics = metrics;
    }

    /** Login: verifica las credenciales y devuelve un JWT. */
    public TokenResponse login(Credentials credentials) {
        Role role = verify(credentials);
        log.info("Login successful for username={}", credentials.username());
        return jwtService.issue(credentials.username(), role);
    }

    /** Emite un token para un usuario recién registrado (ya conocemos su rol). */
    public TokenResponse issueToken(String username, Role role) {
        return jwtService.issue(username, role);
    }

    /**
     * Comprueba usuario y contraseña y devuelve el rol.
     *
     * @throws com.epam.gym_crm.exceptions.AccountLockedException si el username está bloqueado por fuerza bruta
     * @throws AuthenticationException                            si las credenciales no son correctas
     */
    public Role verify(Credentials credentials) {
        if (credentials == null || isBlank(credentials.username()) || isBlank(credentials.password())) {
            throw new AuthenticationException(INVALID_MESSAGE);
        }
        String username = credentials.username();
        loginAttemptService.checkNotBlocked(username);
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, credentials.password()));
            Role role = roleOf(authentication)
                    .orElseThrow(() -> new AuthenticationException(INVALID_MESSAGE));
            loginAttemptService.recordSuccess(username);
            metrics.authAttempt(role.name().toLowerCase(), true);
            return role;
        } catch (org.springframework.security.core.AuthenticationException ex) {
            loginAttemptService.recordFailure(username);
            metrics.authAttempt("unknown", false);
            log.warn("Authentication failed for username={}", username);
            throw new AuthenticationException(INVALID_MESSAGE);
        }
    }

    private static Optional<Role> roleOf(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(Role::fromAuthority)
                .flatMap(Optional::stream)
                .findFirst();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
