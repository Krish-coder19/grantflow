/*
 * ======================================================================
 * FILE: UserSummary.java
 * Small DTO (id, name, e-mail) used inside other DTOs and in pick-lists
 * (e.g. the mentor drop-down), so we don't send full user details everywhere.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import in.lnmiit.grantflow.auth.User;

/** Minimal user reference embedded in other DTOs and pick-lists. */
public record UserSummary(String userId, String name, String email) {

    /** Converts a user to a summary; returns null for null (e.g. no mentor chosen). */
    public static UserSummary from(User u) {
        return u == null ? null : new UserSummary(u.getUserId(), u.getName(), u.getEmail());
    }
}
