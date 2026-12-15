package com.epam.gym_crm.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tokens revocados con el logout. Un JWT es válido hasta que caduca, así que para "cerrar sesión"
 * se guarda su identificador (jti) hasta la fecha de caducidad y el decoder rechaza esos tokens.
 * En memoria: se pierde al reiniciar y no se comparte entre instancias.
 */
@Component
public class TokenDenylist {

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();
    private final Clock clock;

    public TokenDenylist(Clock clock) {
        this.clock = clock;
    }

    public void revoke(String tokenId, Instant expiresAt) {
        if (tokenId == null || expiresAt == null) {
            return;
        }
        Instant now = clock.instant();
        revoked.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
        revoked.put(tokenId, expiresAt);
    }

    public boolean isRevoked(String tokenId) {
        if (tokenId == null) {
            return false;
        }
        Instant expiresAt = revoked.get(tokenId);
        return expiresAt != null && expiresAt.isAfter(clock.instant());
    }
}
