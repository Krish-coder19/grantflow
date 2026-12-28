/*
 * ======================================================================
 * FILE: ApplicationAccess.java
 * Central "who may see / change which application" rules (need-to-know, NFR-006).
 * Used by ApplicationService, DocumentService, FundService, ProgressService.
 * - loadForView(): admin & management see all; applicant only own; mentor only the
 *   ones they mentor (not drafts); reviewer only assigned & not declined;
 *   finance only approved/funded ones.
 * - loadOwned(): only the applicant who owns it (for editing, submitting, uploading).
 * To change who can view applications, edit canView().
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.UserRole;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.review.ReviewAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

/**
 * Need-to-know access to applications (NFR-006, NFR-019): applicants see their own, mentors the ones they
 * mentor, reviewers the ones assigned to them, finance only approved/funded ones, admin and management all.
 */
@Component
@RequiredArgsConstructor
public class ApplicationAccess {

    public static final Set<AppStatus> FUNDED_OR_APPROVED =
            EnumSet.of(AppStatus.APPROVED, AppStatus.FUND_ALLOCATED, AppStatus.IN_PROGRESS, AppStatus.CLOSED);

    private final ApplicationRepository applications;
    private final ReviewAssignmentRepository assignments;

    /** Loads an application by id or throws 404 (no access check). */
    public Application load(String applicationId) {
        return applications.findById(applicationId)
                .orElseThrow(() -> BusinessException.notFound("Application", applicationId));
    }

    /** Decides, per role, whether this user may view this application. */
    public boolean canView(Application a, AuthUser u) {
        return switch (u.role()) {
            case ADMIN, MANAGEMENT -> true;
            case APPLICANT -> a.getApplicant().getUserId().equals(u.userId());
            case MENTOR -> a.getMentor() != null && a.getMentor().getUserId().equals(u.userId())
                    && a.getStatus() != AppStatus.DRAFT;
            case REVIEWER -> assignments.existsByApplication_ApplicationIdAndReviewer_UserIdAndStatusNot(a.getApplicationId(), u.userId(),
                    in.lnmiit.grantflow.common.enums.AssignmentStatus.DECLINED);
            case FINANCE -> FUNDED_OR_APPROVED.contains(a.getStatus());
        };
    }

    /** Loads an application and throws 403 if the user may not view it. */
    public Application loadForView(String applicationId, AuthUser u) {
        Application a = load(applicationId);
        if (!canView(a, u)) {
            throw BusinessException.forbidden("You do not have access to this application.");
        }
        return a;
    }

    /** The application must belong to the logged-in applicant. */
    public Application loadOwned(String applicationId, AuthUser u) {
        Application a = load(applicationId);
        if (!u.is(UserRole.APPLICANT) || !a.getApplicant().getUserId().equals(u.userId())) {
            throw BusinessException.forbidden("Only the applicant who owns this application can do this.");
        }
        return a;
    }
}
