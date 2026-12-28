/*
 * ======================================================================
 * FILE: AuthController.java
 * REST endpoints under /api/auth (UC-001): login, register, logout, get/update own profile.
 * Controllers stay thin: they only read the HTTP request and call AuthService.
 * login, register and reset-password are public (see SecurityConfig); the rest need a token.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.auth.dto.*;
import in.lnmiit.grantflow.auth.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** UC-001 Login, logout, registration and own profile. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** POST /api/auth/login - checks e-mail + password, returns a JWT token and the user. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    /** POST /api/auth/register - self-registration; always creates an APPLICANT and logs them in. */
    @PostMapping("/register")
    public LoginResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    /** POST /api/auth/reset-password - forgot password: e-mail + registered contact number + new password. Public. */
    @PostMapping("/reset-password")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
    }

    /** POST /api/auth/logout - revokes the current token (strips the "Bearer " prefix first). */
    @PostMapping("/logout")
    public void logout(@RequestHeader("Authorization") String authorization) {
        authService.logout(authorization.replaceFirst("^Bearer ", ""));
    }

    /** GET /api/auth/me - the logged-in user's details (frontend calls this on page load). */
    @GetMapping("/me")
    public UserDto me() {
        return authService.me(CurrentUser.get());
    }

    /** PUT /api/auth/me - change own name/contact and optionally the password. */
    @PutMapping("/me")
    public UserDto updateProfile(@Valid @RequestBody ProfileUpdateRequest req) {
        return authService.updateProfile(CurrentUser.get(), req);
    }
}
