/*
 * ======================================================================
 * FILE: ProgressService.java
 * Business logic after funding (UC-014 progress update, UC-015 review it, UC-016 close
 * grant; FR-031 to FR-037). Only the owner can add milestones / updates / the final
 * report, and only while the grant is active = FUND_ALLOCATED or IN_PROGRESS (BR-010).
 * Admin or an assigned reviewer can comment on updates. The admin reviews the final
 * report and closes the grant only after it was ACCEPTED (BR-011); closing also cancels
 * unpaid tranches and refunds the pool (FundService.closeAllocation).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationAccess;
import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.GrantAdministratorRepository;
import in.lnmiit.grantflow.auth.User;
import in.lnmiit.grantflow.auth.UserRepository;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.*;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.document.Document;
import in.lnmiit.grantflow.document.DocumentRepository;
import in.lnmiit.grantflow.fund.FundService;
import in.lnmiit.grantflow.notification.NotificationService;
import in.lnmiit.grantflow.progress.dto.*;
import in.lnmiit.grantflow.progress.dto.ProgressOverviewDto.*;
import in.lnmiit.grantflow.review.ReviewAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;

/**
 * UC-014 Submit Progress Update, UC-015 Review Progress Update, UC-016 Close Grant
 * (FR-031..037, BR-010, BR-011).
 */
@Service
@RequiredArgsConstructor
public class ProgressService {

    /** BR-010: active = funded and not yet closed. */
    private static final EnumSet<AppStatus> ACTIVE_GRANT = EnumSet.of(AppStatus.FUND_ALLOCATED, AppStatus.IN_PROGRESS);

    private final ApplicationAccess access;
    private final MilestoneRepository milestones;
    private final ProgressUpdateRepository updates;
    private final FinalReportRepository finalReports;
    private final DocumentRepository documents;
    private final ReviewAssignmentRepository assignments;
    private final UserRepository users;
    private final GrantAdministratorRepository admins;
    private final FundService fundService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final IdGenerator ids;

    /** Progress tab data for anyone allowed to view the application (not finance or mentor). */
    @Transactional(readOnly = true)
    public ProgressOverviewDto overview(String applicationId, AuthUser u) {
        Application a = access.loadForView(applicationId, u);
        if (u.is(UserRole.FINANCE) || u.is(UserRole.MENTOR)) {
            throw BusinessException.forbidden("Progress reports are visible to the applicant, its reviewers and the grant office.");
        }
        return toOverview(a, u);
    }

    // ------------------------------------------------------------------ FR-034 milestones

    /** Owner adds a milestone to an active grant. */
    @Transactional
    public ProgressOverviewDto addMilestone(String applicationId, MilestoneRequest req, AuthUser u) {
        Application a = activeOwned(applicationId, u);
        Milestone m = new Milestone();
        m.setMilestoneId(ids.next("MS"));
        m.setApplication(a);
        apply(m, req);
        milestones.save(m);
        return toOverview(a, u);
    }

    /** Owner edits a milestone's title, description and target date. */
    @Transactional
    public ProgressOverviewDto updateMilestone(String milestoneId, MilestoneRequest req, AuthUser u) {
        Milestone m = milestone(milestoneId);
        Application a = activeOwned(m.getApplication().getApplicationId(), u);
        apply(m, req);
        return toOverview(a, u);
    }

    /** Owner marks a milestone as achieved. */
    @Transactional
    public ProgressOverviewDto achieveMilestone(String milestoneId, AuthUser u) {
        Milestone m = milestone(milestoneId);
        Application a = activeOwned(m.getApplication().getApplicationId(), u);
        m.markAchieved();
        return toOverview(a, u);
    }

    // ------------------------------------------------------------------ FR-032 / FR-033 progress updates

    /** FR-032 / BR-010 - only for active (funded, not closed) grants. */
    @Transactional
    public ProgressOverviewDto submitUpdate(String applicationId, ProgressRequest req, AuthUser u) {
        Application a = activeOwned(applicationId, u);
        ProgressUpdate p = new ProgressUpdate();
        p.setUpdateId(ids.next("PU"));
        p.setApplication(a);
        p.setDescription(req.description().trim());
        p.setSubmissionDate(LocalDate.now());
        if (req.milestoneId() != null && !req.milestoneId().isBlank()) {
            Milestone m = milestone(req.milestoneId());
            if (!m.getApplication().getApplicationId().equals(applicationId)) {
                throw BusinessException.badRequest("That milestone belongs to another project.");
            }
            p.setMilestone(m);
            if (Boolean.TRUE.equals(req.milestoneAchieved()) && m.getStatus() != MilestoneStatus.ACHIEVED) {
                m.markAchieved();
            }
        }
        updates.save(p);
        notifications.notifyRole(UserRole.ADMIN, NotificationType.PROGRESS_SUBMITTED,
                "New progress update for " + applicationId + ".", applicationId);
        return toOverview(a, u);
    }

    /** FR-033 - grant administrator or a reviewer of the application comments on an update. */
    @Transactional
    public ProgressOverviewDto reviewUpdate(String updateId, CommentRequest req, AuthUser u) {
        ProgressUpdate p = updates.findById(updateId).orElseThrow(() -> BusinessException.notFound("Progress update", updateId));
        Application a = p.getApplication();
        if (!canComment(a, u)) {
            throw BusinessException.forbidden("Only the grant administrator or a reviewer of this project can review progress updates.");
        }
        User reviewer = users.findById(u.userId()).orElseThrow();
        p.setReviewerComments(req.comments().trim());
        p.setReviewedBy(reviewer);
        p.setReviewedOn(LocalDate.now());
        notifications.notify(a.getApplicant(), NotificationType.PROGRESS_REVIEWED,
                reviewer.getName() + " commented on your progress update for " + a.getApplicationId() + ".", a.getApplicationId());
        return toOverview(a, u);
    }

    // ------------------------------------------------------------------ FR-035 / FR-036 final report

    /**
     * FR-035: owner submits (or re-submits after REVISION_REQUIRED) the final report;
     * an attached document must belong to the same project. Admins are notified.
     */
    @Transactional
    public ProgressOverviewDto submitFinalReport(String applicationId, FinalReportRequest req, AuthUser u) {
        Application a = activeOwned(applicationId, u);
        FinalReport r = finalReports.findByApplication_ApplicationId(applicationId).orElse(null);
        if (r != null && r.getStatus() != FinalReportStatus.REVISION_REQUIRED) {
            throw BusinessException.conflict(r.getStatus() == FinalReportStatus.ACCEPTED
                    ? "The final report has already been accepted."
                    : "The final report is already submitted and waiting for review.");
        }
        if (r == null) {
            r = new FinalReport();
            r.setReportId(ids.next("FR"));
            r.setApplication(a);
        }
        r.setSummary(req.summary().trim());
        r.setOutcomes(req.outcomes());
        r.setSubmittedOn(LocalDate.now());
        r.setStatus(FinalReportStatus.SUBMITTED);
        r.setReviewRemarks(null);
        r.setReviewedBy(null);
        r.setReviewedOn(null);
        if (req.documentId() != null && !req.documentId().isBlank()) {
            Document d = documents.findById(req.documentId())
                    .filter(x -> x.getApplication().getApplicationId().equals(applicationId))
                    .orElseThrow(() -> BusinessException.badRequest("Attach a document uploaded for this project."));
            r.setDocument(d);
        }
        finalReports.save(r);
        notifications.notifyRole(UserRole.ADMIN, NotificationType.FINAL_REPORT_SUBMITTED,
                "Final report submitted for " + applicationId + ".", applicationId);
        return toOverview(a, u);
    }

    /** FR-036: admin accepts the final report or asks for a revision (remarks required). */
    @Transactional
    public ProgressOverviewDto reviewFinalReport(String applicationId, FinalReportReviewRequest req, AuthUser u) {
        requireAdmin(u);
        Application a = access.load(applicationId);
        FinalReport r = finalReports.findByApplication_ApplicationId(applicationId)
                .orElseThrow(() -> BusinessException.conflict("No final report has been submitted yet."));
        if (r.getStatus() != FinalReportStatus.SUBMITTED) {
            throw BusinessException.conflict("This final report is not waiting for review.");
        }
        if (!req.accepted() && (req.remarks() == null || req.remarks().isBlank())) {
            throw BusinessException.badRequest("Explain what must be revised in the final report.");
        }
        r.setStatus(req.accepted() ? FinalReportStatus.ACCEPTED : FinalReportStatus.REVISION_REQUIRED);
        r.setReviewRemarks(req.remarks());
        r.setReviewedOn(LocalDate.now());
        r.setReviewedBy(admins.findById(u.userId()).orElseThrow());
        notifications.notify(a.getApplicant(), NotificationType.FINAL_REPORT_REVIEWED,
                "Your final report for " + applicationId + (req.accepted() ? " was accepted." : " needs revision: " + req.remarks()),
                applicationId);
        audit.log(req.accepted() ? "FINAL_REPORT_ACCEPTED" : "FINAL_REPORT_REVISION", "FinalReport", r.getReportId(),
                u.userId(), req.remarks());
        return toOverview(a, u);
    }

    // ------------------------------------------------------------------ FR-031 close grant

    /** UC-016 - only after the project is in progress and the final report is accepted (BR-011). */
    @Transactional
    public ProgressOverviewDto closeGrant(String applicationId, AuthUser u) {
        requireAdmin(u);
        Application a = access.load(applicationId);
        if (a.getStatus() != AppStatus.IN_PROGRESS) {
            throw BusinessException.conflict("Only a grant that is in progress can be closed.");
        }
        boolean accepted = finalReports.findByApplication_ApplicationId(applicationId)
                .map(r -> r.getStatus() == FinalReportStatus.ACCEPTED).orElse(false);
        if (!accepted) {
            throw BusinessException.badRequest("A grant can be closed only after the final report has been submitted and accepted.");
        }
        a.updateStatus(AppStatus.CLOSED);
        fundService.closeAllocation(a, u);
        notifications.notify(a.getApplicant(), NotificationType.GRANT_CLOSED,
                "Your grant " + applicationId + " has been closed. Thank you!", applicationId);
        audit.log("GRANT_CLOSED", "Application", applicationId, u.userId(), null);
        return toOverview(a, u);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Builds the response DTO, including flags that tell the UI which buttons to show
     * (canReport, canComment, canClose).
     */
    private ProgressOverviewDto toOverview(Application a, AuthUser u) {
        boolean owner = u.is(UserRole.APPLICANT) && a.getApplicant().getUserId().equals(u.userId());
        return new ProgressOverviewDto(a.getApplicationId(), a.getTitle(), a.getStatus(),
                owner && ACTIVE_GRANT.contains(a.getStatus()), canComment(a, u),
                u.is(UserRole.ADMIN) && a.getStatus() == AppStatus.IN_PROGRESS,
                milestones.findByApplication_ApplicationIdOrderByTargetDateAsc(a.getApplicationId())
                        .stream().map(MilestoneDto::from).toList(),
                updates.findByApplication_ApplicationIdOrderBySubmissionDateDescUpdateIdDesc(a.getApplicationId())
                        .stream().map(UpdateDto::from).toList(),
                FinalReportDto.from(finalReports.findByApplication_ApplicationId(a.getApplicationId()).orElse(null)));
    }

    /** True for any admin, or a reviewer assigned to this application (not declined). */
    private boolean canComment(Application a, AuthUser u) {
        return u.is(UserRole.ADMIN) || (u.is(UserRole.REVIEWER)
                && assignments.existsByApplication_ApplicationIdAndReviewer_UserIdAndStatusNot(a.getApplicationId(), u.userId(),
                    in.lnmiit.grantflow.common.enums.AssignmentStatus.DECLINED));
    }

    /** Loads the application for its owner and throws 409 unless the grant is active. */
    private Application activeOwned(String applicationId, AuthUser u) {
        Application a = access.loadOwned(applicationId, u);
        if (!ACTIVE_GRANT.contains(a.getStatus())) {
            throw BusinessException.conflict("Progress can be reported only for a funded grant that is not yet closed.");
        }
        return a;
    }

    /** Throws 403 unless the user is an admin. */
    private void requireAdmin(AuthUser u) {
        if (!u.is(UserRole.ADMIN)) throw BusinessException.forbidden("Only the grant administrator can do this.");
    }

    /** Loads a milestone or throws 404. */
    private Milestone milestone(String id) {
        return milestones.findById(id).orElseThrow(() -> BusinessException.notFound("Milestone", id));
    }

    /** Copies the milestone form values onto the entity. */
    private void apply(Milestone m, MilestoneRequest req) {
        m.setTitle(req.title().trim());
        m.setDescription(req.description());
        m.setTargetDate(req.targetDate());
    }
}
