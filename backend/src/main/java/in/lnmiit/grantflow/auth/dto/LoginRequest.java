/*
 * ======================================================================
 * FILE: LoginRequest.java
 * DTO (Data Transfer Object): JSON body of POST /api/auth/login - { email, password }.
 * @NotBlank makes Spring reject empty values with a 400 before AuthService runs.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Login form data. */
public record LoginRequest(@NotBlank String email, @NotBlank String password) {
}
