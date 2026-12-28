/*
 * ======================================================================
 * FILE: AuthUser.java
 * The logged-in user as seen by the backend during one request (userId, name, role,
 * tokenId). JwtAuthFilter builds it from the JWT and stores it in Spring's
 * SecurityContext; services get it via CurrentUser.get() or a controller parameter.
 * It is NOT the database entity - just the data carried in the token.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.security;

import in.lnmiit.grantflow.common.enums.UserRole;

/** The authenticated principal placed in the security context by JwtAuthFilter. */
public record AuthUser(String userId, String name, UserRole role, String tokenId) {

    /** Convenience check, e.g. u.is(UserRole.ADMIN). */
    public boolean is(UserRole r) {
        return role == r;
    }
}
