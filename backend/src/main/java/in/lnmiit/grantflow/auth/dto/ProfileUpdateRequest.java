/*
 * ======================================================================
 * FILE: ProfileUpdateRequest.java
 * DTO: JSON body of PUT /api/auth/me. newPassword is optional; if given, currentPassword
 * must be correct (checked in AuthService.updateProfile) and it must be 8-72 characters.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Editable own-profile fields plus optional password change. */
public record ProfileUpdateRequest(@NotBlank @Size(max = 120) String name, String contactNumber,
                                   String currentPassword,
                                   @Size(min = 8, max = 72, message = "must be at least 8 characters") String newPassword) {
}
