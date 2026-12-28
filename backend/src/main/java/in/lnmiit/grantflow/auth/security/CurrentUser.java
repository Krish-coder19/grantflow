/*
 * ======================================================================
 * FILE: CurrentUser.java
 * Helper to get the logged-in user (AuthUser) from anywhere in the backend, e.g.
 * CurrentUser.get() in a controller. Throws 401 if no valid token was sent.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.security;

import in.lnmiit.grantflow.common.error.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Static access to the logged-in user (NFR-004: protected functionality requires authentication). */
public final class CurrentUser {

    /** Private constructor: static helper class only. */
    private CurrentUser() {
    }

    /** Reads the AuthUser that JwtAuthFilter put in the SecurityContext for this request. */
    public static AuthUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthUser user)) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Please log in to continue.");
        }
        return user;
    }

    /** Shortcut for CurrentUser.get().userId(). */
    public static String id() {
        return get().userId();
    }
}
