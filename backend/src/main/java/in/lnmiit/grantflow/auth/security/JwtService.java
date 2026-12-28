/*
 * ======================================================================
 * FILE: JwtService.java
 * Creates and verifies JWT (JSON Web Token) login tokens using the jjwt library.
 * A token contains: id (random UUID, used for logout), subject = userId, role, name,
 * issued-at and expiry (grantflow.jwt.validity-minutes, default 480 = 8 hours).
 * It is signed with HMAC-SHA using grantflow.jwt.secret, so it cannot be forged or edited.
 * To change the session length, change validity-minutes in application.yml.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.security;

import in.lnmiit.grantflow.auth.User;
import in.lnmiit.grantflow.common.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/** Issues and verifies the signed session tokens used after login (FR-001). */
@Service
public class JwtService {

    private final SecretKey key;
    private final long validityMinutes;

    /** Reads the secret and validity from application.yml and builds the signing key. */
    public JwtService(@Value("${grantflow.jwt.secret}") String secret,
                      @Value("${grantflow.jwt.validity-minutes:480}") long validityMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.validityMinutes = validityMinutes;
    }

    /** Creates a signed token for a user (called after login/registration). */
    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getUserId())
                .claim("role", user.getRole().name())
                .claim("name", user.getName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(validityMinutes * 60)))
                .signWith(key)
                .compact();
    }

    /**
     * Verifies a token; returns its contents, or empty if the signature is wrong,
     * it has expired or it is malformed.
     */
    public Optional<ParsedToken> parse(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            AuthUser user = new AuthUser(c.getSubject(), c.get("name", String.class),
                    UserRole.valueOf(c.get("role", String.class)), c.getId());
            return Optional.of(new ParsedToken(user, c.getExpiration().toInstant()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** A verified token: the user inside it and when it expires. */
    public record ParsedToken(AuthUser user, Instant expiresAt) {
    }
}
