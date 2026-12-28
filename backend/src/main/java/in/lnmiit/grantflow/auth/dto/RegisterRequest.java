/*
 * ======================================================================
 * FILE: RegisterRequest.java
 * DTO: JSON body of POST /api/auth/register (self-registration form). The validation
 * annotations (@NotBlank, @Email, @Size) are checked automatically because the
 * controller parameter is marked @Valid.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import in.lnmiit.grantflow.common.enums.ApplicantCategory;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Self-registration always creates an Applicant; other roles are assigned by an administrator (FR-004). */
public record RegisterRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 72, message = "must be at least 8 characters") String password,
        @NotBlank String contactNumber,   // required: it is used to reset a forgotten password
        @NotNull ApplicantCategory category,
        String employeeId,
        String rollNo,
        String department,
        String designation,
        String researchArea) {
}
