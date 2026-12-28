/*
 * ======================================================================
 * FILE: TokenRevocationList.java
 * Remembers tokens that were logged out (FR-003). A JWT is valid until it expires, so
 * logout works by putting the token id here; JwtAuthFilter rejects listed tokens.
 * Stored in memory (ConcurrentHashMap): it is emptied if the server restarts.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Tokens ended by logout (FR-003). Entries are dropped once the token would have expired anyway. */
@Component
public class TokenRevocationList {

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();

    /** Marks a token id as logged out until its expiry time. */
    public void revoke(String tokenId, Instant expiresAt) {
        revoked.put(tokenId, expiresAt);
    }

    /** True if this token id was logged out. */
    public boolean isRevoked(String tokenId) {
        return revoked.containsKey(tokenId);
    }

    /** Runs every hour (@Scheduled) and forgets tokens that have expired anyway. */
    @Scheduled(fixedDelay = 3_600_000)
    void purgeExpired() {
        Instant now = Instant.now();
        revoked.entrySet().removeIf(e -> e.getValue().isBefore(now));
    }
}
