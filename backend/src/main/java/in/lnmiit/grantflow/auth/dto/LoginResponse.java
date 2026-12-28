/*
 * ======================================================================
 * FILE: LoginResponse.java
 * DTO returned after login/registration: the JWT token and the user's details.
 * The frontend stores the token in localStorage (key "gf_token").
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

/** Token + user returned to the browser. */
public record LoginResponse(String token, UserDto user) {
}
