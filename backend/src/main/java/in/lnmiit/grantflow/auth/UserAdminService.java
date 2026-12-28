/*
 * ======================================================================
 * FILE: UserAdminService.java
 * Admin-only user management (UC-002, FR-004 role assignment): list, view, create,
 * edit, activate/deactivate users. Every method is protected with
 * @PreAuthorize("hasRole('ADMIN')") except activeByRole (pick-lists).
 * Changing a role re-creates the user as the new subclass with the same id/e-mail/password,
 * allowed only if the user has no records in the old role (hasActivity()).
 * All changes are written to the audit log.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.application.ApplicationRepository;
import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.dto.UserDto;
import in.lnmiit.grantflow.auth.dto.UserRequest;
import in.lnmiit.grantflow.auth.dto.UserSummary;
import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.common.enums.NotificationType;
import in.lnmiit.grantflow.common.enums.UserRole;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.decision.DecisionRepository;
import in.lnmiit.grantflow.fund.DisbursementRepository;
import in.lnmiit.grantflow.fund.FundAllocationRepository;
import in.lnmiit.grantflow.fund.UtilizationRecordRepository;
import in.lnmiit.grantflow.notification.NotificationRepository;
import in.lnmiit.grantflow.notification.NotificationService;
import in.lnmiit.grantflow.progress.FinalReportRepository;
import in.lnmiit.grantflow.progress.ProgressUpdateRepository;
import in.lnmiit.grantflow.review.ReviewAssignmentRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** UC-002 Manage Users and FR-004 Role Assignment (administrator only). */
@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final IdGenerator ids;
    private final AuditService audit;
    private final NotificationService notifications;
    private final NotificationRepository notificationRepository;
    private final EntityManager em;
    private final ApplicationRepository applications;
    private final ReviewAssignmentRepository assignments;
    private final DecisionRepository decisions;
    private final FundAllocationRepository allocations;
    private final DisbursementRepository disbursements;
    private final UtilizationRecordRepository utilizations;
    private final ProgressUpdateRepository progressUpdates;
    private final FinalReportRepository finalReports;

    /** Lists all users, or only those of one role if a role filter is given, sorted by name. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<UserDto> list(UserRole role) {
        List<User> list = role == null ? users.findAllByOrderByNameAsc() : users.findByRoleOrderByNameAsc(role);
        return list.stream().map(UserDto::from).toList();
    }

    /** Returns one user's details. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public UserDto get(String userId) {
        return UserDto.from(load(userId));
    }

    /** Active users of one role as a pick-list (mentors for applicants, reviewers for admins). */
    @Transactional(readOnly = true)
    public List<UserSummary> activeByRole(UserRole role) {
        return users.findByRoleOrderByNameAsc(role).stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .map(UserSummary::from).toList();
    }

    /**
     * Creates a user of any role: e-mail must be unique, password required (BCrypt-hashed);
     * UserFactory picks the right subclass. Logged as USER_CREATED.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserDto create(UserRequest req) {
        if (req.password() == null || req.password().isBlank()) {
            throw BusinessException.badRequest("A password is required for a new user.");
        }
        if (users.existsByEmailIgnoreCase(req.email().trim())) {
            throw BusinessException.badRequest("An account with this e-mail already exists.");
        }
        User u = UserFactory.newUser(req.role());
        u.setUserId(ids.next("U"));
        UserFactory.applyProfile(u, req);
        u.setPasswordHash(encoder.encode(req.password()));
        users.save(u);
        audit.log("USER_CREATED", "User", u.getUserId(), CurrentUser.id(), "role=" + u.getRole());
        return UserDto.from(u);
    }

    /**
     * Updates a user. If the role changes (FR-004), the user is re-created as the new subclass with the same
     * userId, e-mail and password. Because roles are disjoint subclasses (A4 §3.2 G1-G4), this is only allowed
     * while the user has no records under the current role.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserDto update(String userId, UserRequest req) {
        User u = load(userId);
        users.findByEmailIgnoreCase(req.email().trim())
                .filter(other -> !other.getUserId().equals(userId))
                .ifPresent(other -> {
                    throw BusinessException.badRequest("An account with this e-mail already exists.");
                });
        if (userId.equals(CurrentUser.id()) && (req.role() != u.getRole() || Boolean.FALSE.equals(req.isActive()))) {
            throw BusinessException.badRequest("You cannot change your own role or deactivate your own account.");
        }

        if (req.role() != u.getRole()) {
            if (hasActivity(u)) {
                throw BusinessException.conflict("This user already has " + u.getRole()
                        + " records, so the role cannot be changed. Create a separate account instead.");
            }
            UserRole oldRole = u.getRole();
            String hash = u.getPasswordHash();
            var createdAt = u.getCreatedAt();
            notificationRepository.deleteAllForUser(userId);
            users.delete(u);
            em.flush();
            User replacement = UserFactory.newUser(req.role());
            replacement.setUserId(userId);
            replacement.setPasswordHash(hash);
            replacement.setCreatedAt(createdAt);
            UserFactory.applyProfile(replacement, req);
            if (req.password() != null && !req.password().isBlank()) {
                replacement.setPasswordHash(encoder.encode(req.password()));
            }
            users.save(replacement);
            audit.log("ROLE_ASSIGNED", "User", userId, CurrentUser.id(), oldRole + " -> " + req.role());
            notifications.notify(replacement, NotificationType.ACCOUNT_UPDATED,
                    "Your GrantFlow role was changed to " + req.role() + ".", userId);
            return UserDto.from(replacement);
        }

        UserFactory.applyProfile(u, req);
        if (req.password() != null && !req.password().isBlank()) {
            u.setPasswordHash(encoder.encode(req.password()));
        }
        audit.log("USER_UPDATED", "User", userId, CurrentUser.id(), "active=" + u.getIsActive());
        return UserDto.from(u);
    }

    /**
     * Activates or deactivates an account. A deactivated user is rejected at login and
     * their current token stops working at once (JwtAuthFilter checks isActive).
     * An admin cannot deactivate themselves.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserDto setActive(String userId, boolean active) {
        if (userId.equals(CurrentUser.id()) && !active) {
            throw BusinessException.badRequest("You cannot deactivate your own account.");
        }
        User u = load(userId);
        u.setIsActive(active);
        audit.log(active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "User", userId, CurrentUser.id(), null);
        return UserDto.from(u);
    }

    /**
     * True if the user already has records under their current role (applications,
     * reviews, decisions, allocations...). Used to block role changes that would orphan data.
     */
    boolean hasActivity(User u) {
        String id = u.getUserId();
        return switch (u.getRole()) {
            case APPLICANT -> applications.existsByApplicant_UserId(id);
            case MENTOR -> applications.existsByMentor_UserId(id);
            case REVIEWER -> assignments.existsByReviewer_UserId(id) || progressUpdates.existsByReviewedBy_UserId(id);
            case ADMIN -> assignments.existsByAssignedBy_UserId(id) || decisions.existsByDecidedBy_UserId(id)
                    || finalReports.existsByReviewedBy_UserId(id) || progressUpdates.existsByReviewedBy_UserId(id);
            case FINANCE -> allocations.existsByProcessedBy_UserId(id) || disbursements.existsByRecordedBy_UserId(id)
                    || utilizations.existsByRecordedBy_UserId(id);
            case MANAGEMENT -> false;
        };
    }

    /** Loads a user by id or throws 404. */
    private User load(String userId) {
        return users.findById(userId).orElseThrow(() -> BusinessException.notFound("User", userId));
    }
}
