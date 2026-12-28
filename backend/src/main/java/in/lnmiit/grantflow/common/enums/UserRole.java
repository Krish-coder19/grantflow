/*
 * ======================================================================
 * FILE: UserRole.java
 * Enum: the six roles. Each user has exactly one role and one matching subclass of User
 * (see UserFactory). The role is put into the JWT and turned into the Spring authority
 * "ROLE_<name>" by JwtAuthFilter, which is what @PreAuthorize("hasRole('ADMIN')") checks.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Roles a user can hold. A4 §1.5 + MENTOR and MANAGEMENT (added for FR-013, FR-046). */
public enum UserRole {
    APPLICANT,
    REVIEWER,
    ADMIN,
    FINANCE,
    MENTOR,
    MANAGEMENT
}
