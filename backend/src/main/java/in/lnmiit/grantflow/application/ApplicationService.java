/*
 * ======================================================================
 * FILE: ApplicationService.java
 * Business logic for applications (component IApplication):
 * create a draft, save the draft, submit / resubmit, withdraw, mentor endorsement, and
 * building the detail view. Each public method is @Transactional, so either all its
 * database changes are saved or none (if an exception is thrown everything is rolled back).
 * SUBMIT FLOW (UC-004): owner check -> call open + eligible (or deadline for a
 * resubmission) -> validationErrors() -> status SUBMITTED -> notifications -> audit log.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import in.lnmiit.grantflow.application.dto.*;
import in.lnmiit.grantflow.application.dto.ApplicationDetailDto.*;
import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.Applicant;
import in.lnmiit.grantflow.auth.ApplicantRepository;
import in.lnmiit.grantflow.auth.FacultyMentor;
import in.lnmiit.grantflow.auth.FacultyMentorRepository;
import in.lnmiit.grantflow.auth.dto.UserSummary;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.*;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.decision.DecisionRepository;
import in.lnmiit.grantflow.document.dto.DocumentDto;
import in.lnmiit.grantflow.grantcall.GrantCall;
import in.lnmiit.grantflow.grantcall.GrantCallRepository;
import in.lnmiit.grantflow.notification.NotificationService;
import in.lnmiit.grantflow.review.ReviewRepository;
import in.lnmiit.grantflow.review.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * IApplication - UC-003 Create/Save Draft, UC-004 Submit, UC-005 Endorse, withdraw (FR-007..013, FR-024, FR-038).
 */
@Service
@RequiredArgsConstructor
public class ApplicationService {

    private static final EnumSet<AppStatus> AWAITING_DECISION =
            EnumSet.of(AppStatus.SUBMITTED, AppStatus.UNDER_REVIEW, AppStatus.RESUBMITTED);

    private final ApplicationRepository applications;
    private final ApplicationAccess access;
    private final ApplicantRepository applicants;
    private final FacultyMentorRepository mentors;
    private final GrantCallRepository calls;
    private final DecisionRepository decisions;
    private final ReviewRepository reviews;
    private final ReviewService reviewService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final IdGenerator ids;

    // ------------------------------------------------------------------ queries

    /** Each role's own list of applications. */
    @Transactional(readOnly = true)
    public List<ApplicationSummaryDto> list(AuthUser u, AppStatus status, String callId) {
        List<Application> list = switch (u.role()) {
            case APPLICANT -> applications.findByApplicant_UserIdOrderBySubmissionDateDesc(u.userId());
            case MENTOR -> applications.findByMentor_UserIdAndStatusNotOrderBySubmissionDateDesc(u.userId(), AppStatus.DRAFT);
            case ADMIN, MANAGEMENT -> applications.search(status, callId);
            case FINANCE -> applications.findByStatusInOrderBySubmissionDateDesc(ApplicationAccess.FUNDED_OR_APPROVED);
            case REVIEWER -> reviewService.applicationsAssignedTo(u.userId());
        };
        return list.stream()
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> callId == null || a.getGrantCall().getCallId().equals(callId))
                .map(ApplicationSummaryDto::from).toList();
    }

    /** Returns the full detail view of one application if the user may see it. */
    @Transactional(readOnly = true)
    public ApplicationDetailDto get(String applicationId, AuthUser u) {
        return toDetail(access.loadForView(applicationId, u), u);
    }

    // ------------------------------------------------------------------ UC-003 create / save draft

    /** Applicant.createApplication(call) - FR-007. The call must be open and the applicant eligible. */
    @Transactional
    public ApplicationDetailDto create(String callId, AuthUser u) {
        Applicant applicant = applicants.findById(u.userId())
                .orElseThrow(() -> BusinessException.forbidden("Only applicants can create applications."));
        GrantCall call = calls.findById(callId).orElseThrow(() -> BusinessException.notFound("Grant call", callId));
        checkCallAndEligibility(call, applicant);

        Budget budget = new Budget();
        budget.setBudgetId(ids.next("BUD"));
        Application a = new Application();
        a.setApplicationId(ids.next("APP", true, 4));
        a.setApplicant(applicant);
        a.setGrantCall(call);
        a.setBudget(budget);
        a.setResearchArea(applicant.getResearchArea());
        applications.save(a);
        return toDetail(a, u);
    }

    /** Application.saveDraft() with the edited details (FR-008, FR-010, FR-011). */
    @Transactional
    public ApplicationDetailDto saveDraft(String applicationId, ApplicationRequest req, AuthUser u) {
        Application a = access.loadOwned(applicationId, u);
        if (!a.isEditable()) {
            throw BusinessException.conflict("This application can no longer be edited (status " + a.getStatus() + ").");
        }
        a.setTitle(trim(req.title()));
        a.setAbstractText(req.abstractText());
        a.setObjectives(req.objectives());
        a.setMethodology(req.methodology());
        a.setResearchArea(trim(req.researchArea()));
        a.setDurationMonths(req.durationMonths());

        if (req.mentorId() == null || req.mentorId().isBlank()) {
            a.setMentor(null);
        } else if (a.getMentor() == null || !a.getMentor().getUserId().equals(req.mentorId())) {
            FacultyMentor m = mentors.findById(req.mentorId())
                    .filter(x -> Boolean.TRUE.equals(x.getIsActive()))
                    .orElseThrow(() -> BusinessException.badRequest("Select a valid faculty mentor."));
            a.setMentor(m);
            a.setEndorsement(null); // a new mentor has to endorse again
        }

        Budget b = a.getBudget();
        b.setJustification(req.budgetJustification());
        if (req.budgetItems() != null) {
            new ArrayList<>(b.getItems()).forEach(b::removeItem);
            for (ApplicationRequest.BudgetItemRequest r : req.budgetItems()) {
                BudgetItem item = new BudgetItem();
                item.setItemId(ids.next("BI", false, 5));
                item.setCategory(r.category());
                item.setDescription(r.description().trim());
                item.setAmount(r.amount());
                item.setYearNo(r.yearNo() == null ? 1 : r.yearNo());
                b.addItem(item);
            }
        }
        if (req.coInvestigators() != null) {
            a.getCoInvestigators().clear(); // aggregation: old CoInvestigator rows are kept, only unlinked
            for (ApplicationRequest.CoInvestigatorRequest r : req.coInvestigators()) {
                CoInvestigator c = new CoInvestigator();
                c.setCoInvId(ids.next("CI", false, 4));
                c.updateDetails(r.name().trim(), r.email().trim(), r.institution(), r.roleInProject());
                a.getCoInvestigators().add(c);
            }
        }
        a.saveDraft();
        return toDetail(a, u);
    }

    // ------------------------------------------------------------------ UC-004 submit

    /**
     * Applicant.submitApplication(app) - UC-004 main flow (A5 collaboration 1.1-1.4) and the resubmission
     * path of State Diagram 01 (REVISION_REQUESTED -> RESUBMITTED -> UNDER_REVIEW).
     */
    @Transactional
    public ApplicationDetailDto submit(String applicationId, AuthUser u) {
        Application a = access.loadOwned(applicationId, u);
        GrantCall call = a.getGrantCall();
        boolean resubmission = a.getStatus() == AppStatus.REVISION_REQUESTED;
        if (a.getStatus() != AppStatus.DRAFT && !resubmission) {
            throw BusinessException.conflict("Only a draft or a returned application can be submitted.");
        }

        // 1.2 isOpen() / BR-003 deadline
        if (resubmission) {
            if (!call.isBeforeDeadline()) {
                throw BusinessException.badRequest("The submission deadline has passed. The revision cannot be resubmitted.");
            }
        } else {
            checkCallAndEligibility(call, a.getApplicant());
        }
        // 1.1 validate() incl. 1.1.1 calculateTotal(), 1.1.2 validateAgainstCap(), 1.1.3 validateFormat()
        List<String> missing = a.validationErrors();
        if (!missing.isEmpty()) {
            throw BusinessException.badRequest("Complete all mandatory fields before submission.", missing);
        }

        if (resubmission) {
            a.resubmit();
            reviewService.startNewRound(a);
            notifications.notify(a.getApplicant(), NotificationType.SUBMISSION_CONFIRMATION,
                    "Your revised application " + a.getApplicationId() + " was resubmitted successfully.", a.getApplicationId());
            notifications.notifyRole(UserRole.ADMIN, NotificationType.APPLICATION_RESUBMITTED,
                    "Application " + a.getApplicationId() + " was revised and resubmitted.", a.getApplicationId());
        } else {
            a.submit(); // 1.3 updateStatus(SUBMITTED)
            // 1.4 send() «create» - confirmation (FR-038)
            notifications.notify(a.getApplicant(), NotificationType.SUBMISSION_CONFIRMATION,
                    "Your application " + a.getApplicationId() + " \"" + a.getTitle() + "\" was submitted successfully.",
                    a.getApplicationId());
            // UC-004 step 9: visible to the administrator for reviewer assignment
            notifications.notifyRole(UserRole.ADMIN, NotificationType.SUBMISSION_CONFIRMATION,
                    "New application " + a.getApplicationId() + " is waiting for reviewer assignment.", a.getApplicationId());
        }
        if (a.getMentor() != null) {
            notifications.notify(a.getMentor(), NotificationType.ENDORSEMENT_REQUESTED,
                    a.getApplicant().getName() + " listed you as mentor on " + a.getApplicationId()
                            + ". Please endorse or comment.", a.getApplicationId());
        }
        audit.log(resubmission ? "APPLICATION_RESUBMITTED" : "APPLICATION_SUBMITTED", "Application",
                a.getApplicationId(), u.userId(), "requested=" + a.getRequestedAmount());
        return toDetail(a, u);
    }

    /** Applicant.withdrawApplication(app) - FR-024, only before a final decision. */
    @Transactional
    public ApplicationDetailDto withdraw(String applicationId, AuthUser u) {
        Application a = access.loadOwned(applicationId, u);
        a.withdraw();
        reviewService.cancelOpenAssignments(a);
        notifications.notifyRole(UserRole.ADMIN, NotificationType.APPLICATION_WITHDRAWN,
                "Application " + a.getApplicationId() + " was withdrawn by the applicant.", a.getApplicationId());
        audit.log("APPLICATION_WITHDRAWN", "Application", a.getApplicationId(), u.userId(), null);
        return toDetail(a, u);
    }

    // ------------------------------------------------------------------ UC-005 endorse

    /** FR-013 - the listed faculty mentor endorses or comments before a decision. */
    @Transactional
    public ApplicationDetailDto endorse(String applicationId, EndorsementRequest req, AuthUser u) {
        Application a = access.load(applicationId);
        if (!u.is(UserRole.MENTOR) || a.getMentor() == null || !a.getMentor().getUserId().equals(u.userId())) {
            throw BusinessException.forbidden("Only the faculty mentor listed on this application can endorse it.");
        }
        if (!AWAITING_DECISION.contains(a.getStatus())) {
            throw BusinessException.conflict("Endorsement is possible only before a decision is recorded.");
        }
        if (!req.endorsed() && (req.comments() == null || req.comments().isBlank())) {
            throw BusinessException.badRequest("Please add comments when not endorsing.");
        }
        MentorEndorsement e = a.getEndorsement();
        if (e == null) {
            e = new MentorEndorsement();
            e.setEndorsementId(ids.next("END"));
            e.setMentor(a.getMentor());
            a.setEndorsement(e);
        }
        e.setEndorsed(req.endorsed());
        e.setComments(req.comments());
        e.setEndorsedOn(LocalDateTime.now());
        notifications.notify(a.getApplicant(), NotificationType.ENDORSEMENT_RECORDED,
                a.getMentor().getName() + (req.endorsed() ? " endorsed" : " commented on") + " your application "
                        + a.getApplicationId() + ".", a.getApplicationId());
        return toDetail(a, u);
    }

    // ------------------------------------------------------------------ helpers

    /** Throws 400 if the call is not open (status/dates) or the applicant is not eligible. */
    private void checkCallAndEligibility(GrantCall call, Applicant applicant) {
        if (!call.isOpen()) {
            throw BusinessException.badRequest("This grant call is closed. New applications cannot be submitted.");
        }
        if (!call.checkEligibility(applicant)) {
            throw BusinessException.badRequest("You are not eligible for this grant call.");
        }
    }

    /**
     * Builds the detail DTO for the screen. Hides data per role: decisions only for owner,
     * staff and finance; reviewer feedback only for owner (anonymous, and only after a
     * decision for that round) and staff (with reviewer names); validation errors only for
     * the owner while editable.
     */
    ApplicationDetailDto toDetail(Application a, AuthUser u) {
        GrantCall c = a.getGrantCall();
        Applicant ap = a.getApplicant();
        boolean owner = u.is(UserRole.APPLICANT) && ap.getUserId().equals(u.userId());
        boolean staff = u.is(UserRole.ADMIN) || u.is(UserRole.MANAGEMENT);

        List<DecisionInfo> decisionList = (owner || staff || u.is(UserRole.FINANCE))
                ? decisions.findByApplication_ApplicationIdOrderByDecidedOnAscDecisionIdAsc(a.getApplicationId())
                .stream().map(DecisionInfo::from).toList()
                : List.of();

        List<FeedbackInfo> feedback = List.of();
        if (owner || staff) {
            // reviews are "released" to the applicant once a decision for that round exists
            int released = AWAITING_DECISION.contains(a.getStatus()) ? a.getReviewRound() - 1 : a.getReviewRound();
            feedback = reviews.findByAssignment_Application_ApplicationIdAndStatus(a.getApplicationId(), ReviewStatus.SUBMITTED)
                    .stream()
                    .filter(r -> staff || r.getAssignment().getRound() <= released)
                    .map(r -> new FeedbackInfo(r.getAssignment().getRound(),
                            staff ? r.getAssignment().getReviewer().getName() : "Reviewer",
                            r.getOverallScore(), r.getRecommendation(), r.getComments(), r.getSubmittedOn()))
                    .toList();
        }

        return new ApplicationDetailDto(
                a.getApplicationId(), a.getTitle(), a.getAbstractText(), a.getObjectives(), a.getMethodology(),
                a.getResearchArea(), a.getDurationMonths(), a.getBudget().calculateTotal(), a.getSubmissionDate(),
                a.getStatus(), a.getReviewRound(), owner && a.isEditable(),
                new ApplicantInfo(ap.getUserId(), ap.getName(), ap.getEmail(), ap.getCategory().name(),
                        ap.getDepartment(), ap.getDesignation(), ap.getEmployeeId(), ap.getRollNo()),
                new CallInfo(c.getCallId(), c.getTitle(), c.getMaxGrantAmount(), c.getMaxDurationMonths(),
                        c.getCloseDate(), c.isOpen()),
                UserSummary.from(a.getMentor()),
                ApplicationDetailDto.budget(a.getBudget()),
                a.getDocuments().stream().map(DocumentDto::from).toList(),
                a.getCoInvestigators().stream().map(ApplicationDetailDto::coInvestigator).toList(),
                ApplicationDetailDto.endorsement(a.getEndorsement()),
                decisionList, feedback,
                owner && a.isEditable() ? a.validationErrors() : List.of());
    }

    /** Null-safe trim of a text field. */
    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
