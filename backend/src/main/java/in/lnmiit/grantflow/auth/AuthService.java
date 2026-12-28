/*
 * ======================================================================
 * FILE: AuthService.java
 * Business logic for authentication (component IAuthentication):
 * - login: find user by e-mail, check BCrypt password + active flag, issue a JWT.
 * - logout: put the token's id on the revocation list.
 * - register: create a new Applicant with a hashed password.
 * - me / updateProfile: read and edit the logged-in user's own profile.
 * Wrong e-mail and wrong password give the SAME message (FR-002) so attackers
 * cannot find out which e-mails exist.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.auth.dto.*;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.auth.security.JwtService;
import in.lnmiit.grantflow.auth.security.TokenRevocationList;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** IAuthentication - login, logout, self-registration and profile (FR-001, FR-002, FR-003, UC-001). */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** FR-002: one generic message, so we never reveal whether the e-mail exists. */
    static final String LOGIN_FAILED = "Invalid email or password.";

    /** Self-registration is limited to institute e-mail addresses (checked in register()). */
    static final String ALLOWED_DOMAIN = "@lnmiit.ac.in";

    /** Forgot password: same message whether the e-mail or the number is wrong. */
    static final String RESET_FAILED = "E-mail and contact number do not match our records.";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final TokenRevocationList revocationList;
    private final IdGenerator ids;

    /**
     * FR-001: returns token + user if e-mail exists, password matches and account is active;
     * otherwise throws 401 with the generic LOGIN_FAILED message.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED));
        if (!user.login(req.password(), encoder)) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED);
        }
        return new LoginResponse(jwtService.issue(user), UserDto.from(user));
    }

    /** User.logout() - the token is revoked for the rest of its lifetime (FR-003). */
    public void logout(String bearerToken) {
        jwtService.parse(bearerToken).ifPresent(t -> revocationList.revoke(t.user().tokenId(), t.expiresAt()));
    }

    /**
     * Creates an Applicant account (e-mail must be unique, password BCrypt-hashed) and
     * returns a token so the user is logged in straight away.
     */
    @Transactional
    public LoginResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        // Only institute e-mails may self-register. To allow another domain, change ALLOWED_DOMAIN.
        if (!email.endsWith(ALLOWED_DOMAIN)) {
            throw BusinessException.badRequest("Only " + ALLOWED_DOMAIN + " e-mail addresses can register.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw BusinessException.badRequest("An account with this e-mail already exists.");
        }
        Applicant a = new Applicant();
        a.setUserId(ids.next("U"));
        a.setName(req.name().trim());
        a.setEmail(email);
        a.setPasswordHash(encoder.encode(req.password()));
        a.setContactNumber(req.contactNumber());
        a.setCategory(req.category());
        a.setEmployeeId(req.employeeId());
        a.setRollNo(req.rollNo());
        a.setDepartment(req.department());
        a.setDesignation(req.designation());
        a.setResearchArea(req.researchArea());
        users.save(a);
        return new LoginResponse(jwtService.issue(a), UserDto.from(a));
    }

    /**
     * Forgot password (POST /api/auth/reset-password). The e-mail and the registered contact
     * number must both match; then the password is replaced by a new BCrypt hash.
     * Numbers are compared on digits only, so "98290 12345" and "9829012345" match.
     * One generic error message, so it never reveals whether the e-mail exists (like FR-002).
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        String given = digits(req.contactNumber());
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .filter(x -> !given.isEmpty() && given.equals(digits(x.getContactNumber())))
                .orElseThrow(() -> BusinessException.badRequest(RESET_FAILED));
        u.setPasswordHash(encoder.encode(req.newPassword()));
    }

    /** Keeps only the digits of a phone number ("" for null). */
    private static String digits(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    /** Returns the full profile of the logged-in user. */
    @Transactional(readOnly = true)
    public UserDto me(AuthUser current) {
        return UserDto.from(load(current.userId()));
    }

    /** User.updateProfile() plus optional password change. */
    @Transactional
    public UserDto updateProfile(AuthUser current, ProfileUpdateRequest req) {
        User u = load(current.userId());
        u.updateProfile(req.name(), req.contactNumber());
        if (req.newPassword() != null && !req.newPassword().isBlank()) {
            if (req.currentPassword() == null || !encoder.matches(req.currentPassword(), u.getPasswordHash())) {
                throw BusinessException.badRequest("Current password is incorrect.");
            }
            u.setPasswordHash(encoder.encode(req.newPassword()));
        }
        return UserDto.from(u);
    }

    /** Loads a user by id or throws 404. */
    private User load(String userId) {
        return users.findById(userId).orElseThrow(() -> BusinessException.notFound("User", userId));
    }
}
