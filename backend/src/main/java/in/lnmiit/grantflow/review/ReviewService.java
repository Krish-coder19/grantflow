/*
 * ======================================================================
 * FILE: ReviewService.java
 * Business logic for reviewer assignment and reviews (component IReview, UC-006, UC-007).
 * - assign: admin only; application must be awaiting a decision; reviewer active, not
 *   already assigned, and below maxActiveReviews; moves app to UNDER_REVIEW; notifies.
 * - accept / decline / declareConflict: only the assigned reviewer (own()).
 * - saveDraft / submit: reviewer must have ACCEPTED and the app must be UNDER_REVIEW;
 *   submit validates all scores, recommendation and comments, then completes the
 *   assignment and notifies the admin (and again when ALL reviews are done).
 * - consolidated: average score + recommendation counts for the admin (FR-018).
 * - startNewRound: after resubmission, previous reviewers get a new assignment.
 * ======================================================================
 */
package in.lnmiit.grantflow.review;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationRepository;
import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.GrantAdministrator;
import in.lnmiit.grantflow.auth.GrantAdministratorRepository;
import in.lnmiit.grantflow.auth.Reviewer;
import in.lnmiit.grantflow.auth.ReviewerRepository;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.*;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.grantcall.EvaluationCriterion;
import in.lnmiit.grantflow.grantcall.dto.CriterionDto;
import in.lnmiit.grantflow.notification.NotificationService;
import in.lnmiit.grantflow.review.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** IReview - UC-006 Assign Reviewers and UC-007 Review Application (FR-014..018, FR-039, BR-004). */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final EnumSet<AssignmentStatus> ACTIVE = EnumSet.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED);
    private static final EnumSet<AppStatus> ASSIGNABLE =
            EnumSet.of(AppStatus.SUBMITTED, AppStatus.UNDER_REVIEW, AppStatus.RESUBMITTED);

    private final ReviewAssignmentRepository assignments;
    private final ReviewRepository reviews;
    private final ApplicationRepository applications;
    private final ReviewerRepository reviewers;
    private final GrantAdministratorRepository admins;
    private final NotificationService notifications;
    private final AuditService audit;
    private final IdGenerator ids;

    // ------------------------------------------------------------------ UC-006 assign

    /** GrantAdministrator.assignReviewer(app, r, due) - A5 UC-007 messages 1, 1.1, 1.2. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public AssignmentDto assign(String applicationId, AssignRequest req, AuthUser user) {
        Application app = applications.findById(applicationId)
                .orElseThrow(() -> BusinessException.notFound("Application", applicationId));
        if (!ASSIGNABLE.contains(app.getStatus())) {
            throw BusinessException.conflict("Reviewers can be assigned only to submitted applications that are awaiting a decision.");
        }
        Reviewer reviewer = reviewers.findById(req.reviewerId())
                .filter(r -> Boolean.TRUE.equals(r.getIsActive()))
                .orElseThrow(() -> BusinessException.badRequest("Select an active reviewer."));
        boolean already = assignments.findByApplication_ApplicationIdAndRound(applicationId, app.getReviewRound()).stream()
                .anyMatch(a -> a.getReviewer().getUserId().equals(reviewer.getUserId()) && a.getStatus() != AssignmentStatus.DECLINED);
        if (already) {
            throw BusinessException.badRequest(reviewer.getName() + " is already assigned to this application.");
        }
        long active = assignments.countByReviewer_UserIdAndStatusIn(reviewer.getUserId(), ACTIVE);
        if (active >= reviewer.getMaxActiveReviews()) {
            throw BusinessException.badRequest(reviewer.getName() + " already has the maximum number of active reviews ("
                    + reviewer.getMaxActiveReviews() + ").");
        }
        GrantAdministrator admin = admins.findById(user.userId()).orElseThrow();

        ReviewAssignment ra = new ReviewAssignment();
        ra.setAssignmentId(ids.next("RA"));
        ra.setApplication(app);
        ra.setReviewer(reviewer);
        ra.setAssignedBy(admin);
        ra.setAssignedOn(LocalDate.now());
        ra.setDueDate(req.dueDate());
        ra.setRound(app.getReviewRound());
        assignments.save(ra);

        if (app.getStatus() != AppStatus.UNDER_REVIEW) {
            app.updateStatus(AppStatus.UNDER_REVIEW); // 1.1 updateStatus(UNDER_REVIEW)
        }
        notifications.notify(reviewer, NotificationType.REVIEW_ASSIGNED, // 1.2 send() «create» (D2, FR-039)
                "You have been assigned application " + app.getApplicationId() + " \"" + app.getTitle()
                        + "\" for review. Due " + req.dueDate() + ".", ra.getAssignmentId());
        audit.log("REVIEWER_ASSIGNED", "Application", applicationId, user.userId(), reviewer.getUserId());
        return AssignmentDto.from(ra);
    }

    /** All assignments of an application (admin view). */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    @Transactional(readOnly = true)
    public List<AssignmentDto> forApplication(String applicationId) {
        return assignments.findByApplication_ApplicationIdOrderByRoundAscAssignedOnAsc(applicationId).stream()
                .map(AssignmentDto::from).toList();
    }

    // ------------------------------------------------------------------ reviewer side

    /** Reviewer.viewAssignments() - also the reviewer's review history. */
    @PreAuthorize("hasRole('REVIEWER')")
    @Transactional(readOnly = true)
    public List<AssignmentDto> myAssignments(AuthUser u) {
        return assignments.findByReviewer_UserIdOrderByDueDateAsc(u.userId()).stream().map(AssignmentDto::from).toList();
    }

    /** Applications a reviewer can open (assigned and not declined). */
    @Transactional(readOnly = true)
    public List<Application> applicationsAssignedTo(String reviewerId) {
        return assignments.findByReviewer_UserIdOrderByDueDateAsc(reviewerId).stream()
                .filter(a -> a.getStatus() != AssignmentStatus.DECLINED)
                .map(ReviewAssignment::getApplication)
                .distinct().toList();
    }

    /** ReviewAssignment.accept() with the State Diagram 02 guard "active reviews < maxActiveReviews". */
    @Transactional
    public AssignmentDto accept(String assignmentId, AuthUser u) {
        ReviewAssignment ra = own(assignmentId, u);
        long accepted = assignments.countByReviewer_UserIdAndStatusIn(u.userId(), EnumSet.of(AssignmentStatus.ACCEPTED));
        if (accepted >= ra.getReviewer().getMaxActiveReviews()) {
            throw BusinessException.badRequest("You already have the maximum number of active reviews.");
        }
        ra.accept();
        return AssignmentDto.from(ra);
    }

    /** ReviewAssignment.decline(reason) - conflict of interest; administrator must reassign. */
    @Transactional
    public AssignmentDto decline(String assignmentId, String reason, AuthUser u) {
        ReviewAssignment ra = own(assignmentId, u);
        ra.decline(reason);
        notifyDeclined(ra);
        return AssignmentDto.from(ra);
    }

    /** Reviewer.declareConflict(a) after accepting: ACCEPTED -> DECLINED; a draft review is discarded. */
    @Transactional
    public AssignmentDto declareConflict(String assignmentId, String reason, AuthUser u) {
        ReviewAssignment ra = own(assignmentId, u);
        ra.declareConflict(reason);
        if (ra.getReview() != null) {
            reviews.delete(ra.getReview());
            ra.setReview(null);
        }
        notifyDeclined(ra);
        return AssignmentDto.from(ra);
    }

    /** UC-007 steps 2-3: the review form with criteria and any saved draft. */
    @Transactional(readOnly = true)
    public ReviewFormDto form(String assignmentId, AuthUser u) {
        ReviewAssignment ra = viewable(assignmentId, u);
        return new ReviewFormDto(AssignmentDto.from(ra), criteriaOf(ra).stream().map(CriterionDto::from).toList(),
                ReviewDto.from(ra.getReview()));
    }

    /** Review.saveDraft() - incomplete evaluations are kept as draft and not counted. */
    @Transactional
    public ReviewFormDto saveDraft(String assignmentId, ReviewRequest req, AuthUser u) {
        ReviewAssignment ra = own(assignmentId, u);
        Review r = applyToReview(ra, req);
        r.saveDraft();
        return form(assignmentId, u);
    }

    /**
     * Reviewer.submitReview(r) - UC-007 steps 4-8 / A5 messages 5-8.1: validate, submit, mark the assignment
     * completed and notify the administrator once all assigned reviews are complete.
     */
    @Transactional
    public ReviewFormDto submit(String assignmentId, ReviewRequest req, AuthUser u) {
        ReviewAssignment ra = own(assignmentId, u);
        Review r = applyToReview(ra, req);
        r.submit(criteriaOf(ra));
        ra.markCompleted();

        Application app = ra.getApplication();
        notifications.notifyRole(UserRole.ADMIN, NotificationType.REVIEW_SUBMITTED,
                ra.getReviewer().getName() + " submitted a review for " + app.getApplicationId() + ".", app.getApplicationId());
        if (roundComplete(app)) {
            notifications.notifyRole(UserRole.ADMIN, NotificationType.ALL_REVIEWS_COMPLETE,
                    "All assigned reviews for " + app.getApplicationId() + " are complete. A decision can be recorded.",
                    app.getApplicationId());
        }
        audit.log("REVIEW_SUBMITTED", "Review", r.getReviewId(), u.userId(),
                "application=" + app.getApplicationId() + ", recommendation=" + r.getRecommendation());
        return form(assignmentId, u);
    }

    // ------------------------------------------------------------------ FR-018 consolidated view

    /**
     * Summary for the admin of the CURRENT round: completed / pending / declined counts,
     * average overall score, how many reviewers recommended APPROVE/REJECT/REVISE, plus
     * every assignment (all rounds) with its submitted review.
     */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    @Transactional(readOnly = true)
    public ConsolidatedReviewDto consolidated(String applicationId) {
        Application app = applications.findById(applicationId)
                .orElseThrow(() -> BusinessException.notFound("Application", applicationId));
        List<ReviewAssignment> all = assignments.findByApplication_ApplicationIdOrderByRoundAscAssignedOnAsc(applicationId);
        List<ReviewAssignment> current = all.stream().filter(a -> a.getRound() == app.getReviewRound()).toList();
        List<Review> submitted = current.stream().map(ReviewAssignment::getReview)
                .filter(r -> r != null && r.getStatus() == ReviewStatus.SUBMITTED).toList();

        BigDecimal avg = submitted.isEmpty() ? null : submitted.stream().map(Review::getOverallScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(submitted.size()), 2, RoundingMode.HALF_UP);
        Map<Recommendation, Long> recs = submitted.stream()
                .collect(Collectors.groupingBy(Review::getRecommendation, () -> new EnumMap<>(Recommendation.class), Collectors.counting()));

        int completed = (int) current.stream().filter(a -> a.getStatus() == AssignmentStatus.COMPLETED).count();
        int pending = (int) current.stream().filter(a -> ACTIVE.contains(a.getStatus())).count();
        int declined = (int) current.stream().filter(a -> a.getStatus() == AssignmentStatus.DECLINED).count();

        List<ConsolidatedReviewDto.Entry> entries = all.stream()
                .map(a -> new ConsolidatedReviewDto.Entry(AssignmentDto.from(a),
                        a.getReview() != null && a.getReview().getStatus() == ReviewStatus.SUBMITTED
                                ? ReviewDto.from(a.getReview()) : null))
                .toList();
        return new ConsolidatedReviewDto(applicationId, app.getReviewRound(), completed, pending, declined,
                completed > 0 && pending == 0, avg, recs, entries);
    }

    /** BR-004 helper: number of completed reviews in the application's current round. */
    @Transactional(readOnly = true)
    public long completedInCurrentRound(Application app) {
        return assignments.findByApplication_ApplicationIdAndRound(app.getApplicationId(), app.getReviewRound()).stream()
                .filter(a -> a.getStatus() == AssignmentStatus.COMPLETED).count();
    }

    /** All non-declined assignments of the current round are completed (and there is at least one). */
    @Transactional(readOnly = true)
    public boolean roundComplete(Application app) {
        List<ReviewAssignment> current = assignments.findByApplication_ApplicationIdAndRound(app.getApplicationId(), app.getReviewRound());
        boolean anyCompleted = current.stream().anyMatch(a -> a.getStatus() == AssignmentStatus.COMPLETED);
        boolean anyOpen = current.stream().anyMatch(a -> ACTIVE.contains(a.getStatus()));
        return anyCompleted && !anyOpen;
    }

    // ------------------------------------------------------------------ resubmission / withdrawal hooks

    /**
     * State Diagram 01: RESUBMITTED -> UNDER_REVIEW "reviewers re-notified". The reviewers who completed the
     * previous round get a new assignment for the new round.
     */
    @Transactional
    public void startNewRound(Application app) {
        int previous = app.getReviewRound() - 1;
        List<ReviewAssignment> last = assignments.findByApplication_ApplicationIdAndRound(app.getApplicationId(), previous)
                .stream().filter(a -> a.getStatus() == AssignmentStatus.COMPLETED).toList();
        for (ReviewAssignment old : last) {
            ReviewAssignment ra = new ReviewAssignment();
            ra.setAssignmentId(ids.next("RA"));
            ra.setApplication(app);
            ra.setReviewer(old.getReviewer());
            ra.setAssignedBy(old.getAssignedBy());
            ra.setAssignedOn(LocalDate.now());
            ra.setDueDate(LocalDate.now().plusDays(14));
            ra.setRound(app.getReviewRound());
            assignments.save(ra);
            notifications.notify(old.getReviewer(), NotificationType.REVIEW_ASSIGNED,
                    "Application " + app.getApplicationId() + " was revised and resubmitted. Please review it again (round "
                            + app.getReviewRound() + ").", ra.getAssignmentId());
        }
        if (!last.isEmpty()) {
            app.updateStatus(AppStatus.UNDER_REVIEW);
        }
    }

    /** When the application is withdrawn: open assignments of the current round are closed. */
    @Transactional
    public void cancelOpenAssignments(Application app) {
        assignments.findByApplication_ApplicationIdAndRound(app.getApplicationId(), app.getReviewRound())
                .forEach(ReviewAssignment::cancelBecauseWithdrawn);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Shared by saveDraft and submit: checks the assignment is ACCEPTED and the application is
     * UNDER_REVIEW, creates the Review on first use, then copies scores (each must belong to
     * the call's criteria and be in range), recommendation and comments onto it.
     */
    private Review applyToReview(ReviewAssignment ra, ReviewRequest req) {
        if (ra.getStatus() != AssignmentStatus.ACCEPTED) {
            throw BusinessException.conflict(ra.getStatus() == AssignmentStatus.PENDING
                    ? "Accept the assignment before starting the review."
                    : "This assignment is " + ra.getStatus() + " and can no longer be reviewed.");
        }
        if (ra.getApplication().getStatus() != AppStatus.UNDER_REVIEW) {
            throw BusinessException.conflict("The application is no longer under review.");
        }
        Review r = ra.getReview();
        if (r == null) {
            r = new Review();
            r.setReviewId(ids.next("REV"));
            r.setAssignment(ra);
            ra.setReview(r);
            reviews.save(r);
        }
        Map<String, EvaluationCriterion> byId = criteriaOf(ra).stream()
                .collect(Collectors.toMap(EvaluationCriterion::getCriterionId, Function.identity()));
        if (req.scores() != null) {
            for (ReviewRequest.ScoreEntry s : req.scores()) {
                EvaluationCriterion c = byId.get(s.criterionId());
                if (c == null) throw BusinessException.badRequest("Unknown criterion " + s.criterionId() + " for this call.");
                r.addScore(c, s.score(), s.remark(), ids.next("CS", false, 5));
            }
        }
        r.setRecommendation(req.recommendation());
        r.setComments(req.comments());
        return r;
    }

    /** The evaluation criteria of the call this assignment's application belongs to. */
    private List<EvaluationCriterion> criteriaOf(ReviewAssignment ra) {
        return ra.getApplication().getGrantCall().getEvaluationCriteria();
    }

    /** Loads an assignment and throws 403 unless it belongs to the logged-in reviewer. */
    private ReviewAssignment own(String assignmentId, AuthUser u) {
        ReviewAssignment ra = assignments.findById(assignmentId)
                .orElseThrow(() -> BusinessException.notFound("Assignment", assignmentId));
        if (!u.is(UserRole.REVIEWER) || !ra.getReviewer().getUserId().equals(u.userId())) {
            throw BusinessException.forbidden("This assignment belongs to another reviewer.");
        }
        return ra;
    }

    /** Loads an assignment for reading: its reviewer, any admin or management may view it. */
    private ReviewAssignment viewable(String assignmentId, AuthUser u) {
        ReviewAssignment ra = assignments.findById(assignmentId)
                .orElseThrow(() -> BusinessException.notFound("Assignment", assignmentId));
        boolean mine = u.is(UserRole.REVIEWER) && ra.getReviewer().getUserId().equals(u.userId());
        if (!mine && !u.is(UserRole.ADMIN) && !u.is(UserRole.MANAGEMENT)) {
            throw BusinessException.forbidden("This assignment belongs to another reviewer.");
        }
        return ra;
    }

    /** Tells the admins a reviewer declined (so they can assign someone else) and audit-logs it. */
    private void notifyDeclined(ReviewAssignment ra) {
        notifications.notifyRole(UserRole.ADMIN, NotificationType.REVIEW_ASSIGNED,
                ra.getReviewer().getName() + " declined application " + ra.getApplication().getApplicationId()
                        + " (conflict of interest). Please assign another reviewer.", ra.getApplication().getApplicationId());
        audit.log("ASSIGNMENT_DECLINED", "ReviewAssignment", ra.getAssignmentId(), ra.getReviewer().getUserId(),
                ra.getDeclineReason());
    }
}
