/*
 * ======================================================================
 * FILE: DecisionService.java
 * Business logic for decisions (component IDecision, UC-008 approve, UC-009 reject,
 * UC-010 request revision). Admin only. Rules checked in record():
 * - application must be UNDER_REVIEW;
 * - at least one completed review in the current round (BR-004);
 * - REVISE only when all assigned reviews are complete (State Diagram 01 guard);
 * - approved amount <= requested amount and <= the call's max grant (BR-013);
 * - rejection/revision must have remarks (Decision.record(), BR-006).
 * Then it updates the status, saves the decision, notifies the applicant (and finance
 * on approval) and writes the audit log.
 * To change approval rules, edit record() here.
 * ======================================================================
 */
package in.lnmiit.grantflow.decision;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationRepository;
import in.lnmiit.grantflow.application.dto.ApplicationDetailDto.DecisionInfo;
import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.GrantAdministratorRepository;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.DecisionOutcome;
import in.lnmiit.grantflow.common.enums.NotificationType;
import in.lnmiit.grantflow.common.enums.UserRole;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.decision.dto.DecisionRequest;
import in.lnmiit.grantflow.notification.NotificationService;
import in.lnmiit.grantflow.review.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * IDecision - UC-008 Approve, UC-009 Reject, UC-010 Request Revision (FR-019..025, BR-004..006, BR-013).
 * Mirrors A5 UC-007 messages 9, 9.1 (reads the reviews, D7) and 9.2 (applies the outcome).
 */
@Service
@RequiredArgsConstructor
public class DecisionService {

    private final ApplicationRepository applications;
    private final DecisionRepository decisions;
    private final GrantAdministratorRepository admins;
    private final ReviewService reviewService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final IdGenerator ids;

    /** GrantAdministrator.recordDecision(app) : Decision */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public DecisionInfo record(String applicationId, DecisionRequest req, AuthUser user) {
        Application app = applications.findById(applicationId)
                .orElseThrow(() -> BusinessException.notFound("Application", applicationId));
        if (app.getStatus() != AppStatus.UNDER_REVIEW) {
            throw BusinessException.conflict("A decision can be recorded only while the application is under review.");
        }
        // BR-004 / US-008 AC-01: at least one completed review in the current round
        if (reviewService.completedInCurrentRound(app) < 1) {
            throw BusinessException.badRequest("The application must have at least one completed review before a decision can be recorded.");
        }
        // State Diagram 01 guard for REVISE: all reviews complete
        if (req.outcome() == DecisionOutcome.REVISE && !reviewService.roundComplete(app)) {
            throw BusinessException.badRequest("All assigned reviews must be complete before requesting a revision.");
        }
        if (req.outcome() == DecisionOutcome.APPROVED && req.approvedAmount() != null) {
            if (req.approvedAmount().compareTo(app.getRequestedAmount()) > 0) {
                throw BusinessException.badRequest("Approved amount cannot exceed the requested amount ("
                        + inr(app.getRequestedAmount()) + ").");
            }
            if (req.approvedAmount().compareTo(app.getGrantCall().getMaxGrantAmount()) > 0) { // BR-013
                throw BusinessException.badRequest("Approved amount cannot exceed the grant call limit ("
                        + inr(app.getGrantCall().getMaxGrantAmount()) + ").");
            }
        }

        Decision d = new Decision();
        d.setDecisionId(ids.next("DEC"));
        d.setApplication(app);
        d.setDecidedBy(admins.findById(user.userId()).orElseThrow()); // BR-005 authorised administrator
        d.setOutcome(req.outcome());
        d.setApprovedAmount(req.approvedAmount());
        d.setRemarks(req.remarks() == null ? null : req.remarks().trim());
        d.record();             // BR-006 reason for rejection, amount for approval
        d.finalizeDecision();   // 9.2 updateStatus(APPROVED / REJECTED / REVISION_REQUESTED)
        decisions.save(d);      // FR-025 decision, decision-maker and date are kept

        String msg = switch (d.getOutcome()) {
            case APPROVED -> "Your application " + app.getApplicationId() + " was APPROVED for " + inr(d.getApprovedAmount()) + ".";
            case REJECTED -> "Your application " + app.getApplicationId() + " was not approved. Reason: " + d.getRemarks();
            case REVISE -> "Revision requested for " + app.getApplicationId() + ": " + d.getRemarks();
        };
        notifications.notify(app.getApplicant(), d.getOutcome() == DecisionOutcome.REVISE
                ? NotificationType.REVISION_REQUESTED : NotificationType.DECISION_RECORDED, msg, app.getApplicationId());
        if (d.isApproved()) {
            notifications.notifyRole(UserRole.FINANCE, NotificationType.DECISION_RECORDED,
                    "Application " + app.getApplicationId() + " was approved and is awaiting fund allocation.", app.getApplicationId());
        }
        audit.log("DECISION_" + d.getOutcome(), "Application", applicationId, user.userId(),
                d.getDecisionId() + (d.getApprovedAmount() != null ? " amount=" + d.getApprovedAmount() : "")
                        + (d.getRemarks() != null ? " remarks=" + d.getRemarks() : ""));
        return DecisionInfo.from(d);
    }

    /** Formats an amount in Indian style for messages, e.g. 420000 -> "Rs. 4,20,000". */
    static String inr(java.math.BigDecimal v) {
        return "Rs. " + NumberFormat.getNumberInstance(Locale.of("en", "IN")).format(v);
    }
}
