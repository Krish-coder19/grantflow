/*
 * ======================================================================
 * FILE: UserController.java
 * REST endpoints under /api/users for the admin "Manage Users" screen, plus the
 * pick-lists of mentors (for applicants) and reviewers (for admins).
 * Role checks are done inside UserAdminService (@PreAuthorize).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.auth.dto.UserDto;
import in.lnmiit.grantflow.auth.dto.UserRequest;
import in.lnmiit.grantflow.auth.dto.UserSummary;
import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-002 Manage Users (FR-004) plus pick-lists of mentors and reviewers. */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserAdminService service;

    /** GET /api/users?role=REVIEWER - list users, optional role filter. */
    @GetMapping
    public List<UserDto> list(@RequestParam(required = false) UserRole role) {
        return service.list(role);
    }

    /** GET /api/users/{id} - one user. */
    @GetMapping("/{id}")
    public UserDto get(@PathVariable String id) {
        return service.get(id);
    }

    /** POST /api/users - admin creates a user of any role. */
    @PostMapping
    public UserDto create(@Valid @RequestBody UserRequest req) {
        return service.create(req);
    }

    /** PUT /api/users/{id} - admin edits a user (may change the role, FR-004). */
    @PutMapping("/{id}")
    public UserDto update(@PathVariable String id, @Valid @RequestBody UserRequest req) {
        return service.update(id, req);
    }

    /** POST /api/users/{id}/activate - re-enable an account. */
    @PostMapping("/{id}/activate")
    public UserDto activate(@PathVariable String id) {
        return service.setActive(id, true);
    }

    /** POST /api/users/{id}/deactivate - disable an account (cannot log in any more). */
    @PostMapping("/{id}/deactivate")
    public UserDto deactivate(@PathVariable String id) {
        return service.setActive(id, false);
    }

    /** Faculty mentors an applicant can pick (FR-008). */
    @GetMapping("/mentors")
    public List<UserSummary> mentors() {
        return service.activeByRole(UserRole.MENTOR);
    }

    /** Reviewers an administrator can assign (FR-014). */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/reviewers")
    public List<UserSummary> reviewers() {
        return service.activeByRole(UserRole.REVIEWER);
    }
}
