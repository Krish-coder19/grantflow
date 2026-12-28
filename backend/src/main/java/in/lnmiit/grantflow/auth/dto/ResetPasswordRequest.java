/*
 * ======================================================================
 * FILE: ResetPasswordRequest.java
 * DTO: JSON body of POST /api/auth/reset-password - { email, contactNumber, newPassword }.
 * Used by the "Forgot password?" page: the user proves who they are with their registered
 * contact number instead of the old password.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Forgot-password form data. Same password rule as registration (8-72 characters). */
public record ResetPasswordRequest(
        @NotBlank @Email String email,
        @NotBlank String contactNumber,
        @NotBlank @Size(min = 8, max = 72, message = "must be at least 8 characters") String newPassword) {
}
