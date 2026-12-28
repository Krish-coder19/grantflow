/*
 * ======================================================================
 * FILE: ApplicationDetailDto.java
 * DTO: everything the application detail screen needs in ONE response (proposal, applicant,
 * call limits, mentor, budget, documents, team, endorsement, decision history, reviewer
 * feedback, validation errors). The nested records are small read-only views.
 * Built by ApplicationService.toDetail().
 * ======================================================================
 */
package in.lnmiit.grantflow.application.dto;

import in.lnmiit.grantflow.application.*;
import in.lnmiit.grantflow.auth.dto.UserSummary;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.BudgetCategory;
import in.lnmiit.grantflow.common.enums.DecisionOutcome;
import in.lnmiit.grantflow.common.enums.Recommendation;
import in.lnmiit.grantflow.decision.Decision;
import in.lnmiit.grantflow.document.dto.DocumentDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Full application view used by the application, review, decision and finance screens. */
public record ApplicationDetailDto(
        String applicationId, String title, String abstractText, String objectives, String methodology,
        String researchArea, Integer durationMonths, BigDecimal requestedAmount, LocalDate submissionDate,
        AppStatus status, int reviewRound, boolean editable,
        ApplicantInfo applicant, CallInfo grantCall, UserSummary mentor,
        BudgetInfo budget, List<DocumentDto> documents, List<CoInvestigatorInfo> coInvestigators,
        EndorsementInfo endorsement, List<DecisionInfo> decisions, List<FeedbackInfo> reviewFeedback,
        List<String> validationErrors) {

    /** Applicant details shown on the application. */
    public record ApplicantInfo(String userId, String name, String email, String category, String department,
                                String designation, String employeeId, String rollNo) {
    }

    /** The call's limits (max amount, max duration, deadline, open?) shown next to the form. */
    public record CallInfo(String callId, String title, BigDecimal maxGrantAmount, int maxDurationMonths,
                           LocalDate closeDate, Boolean isOpen) {
    }

    /** Budget header with its items. */
    public record BudgetInfo(String budgetId, BigDecimal totalAmount, String currency, String justification,
                             List<BudgetItemInfo> items) {
    }

    /** One budget line. */
    public record BudgetItemInfo(String itemId, BudgetCategory category, String description, BigDecimal amount, int yearNo) {
    }

    /** One team member. */
    public record CoInvestigatorInfo(String coInvId, String name, String email, String institution, String roleInProject) {
    }

    /** The mentor's endorsement. */
    public record EndorsementInfo(Boolean endorsed, String comments, LocalDateTime endorsedOn, String mentorName) {
    }

    /** One recorded decision (outcome, amount, remarks, date, who decided). */
    public record DecisionInfo(String decisionId, DecisionOutcome outcome, BigDecimal approvedAmount, String remarks,
                               LocalDate decidedOn, String decidedBy) {
        /** Converts a Decision entity to DecisionInfo. */
        public static DecisionInfo from(Decision d) {
            return new DecisionInfo(d.getDecisionId(), d.getOutcome(), d.getApprovedAmount(), d.getRemarks(),
                    d.getDecidedOn(), d.getDecidedBy().getName());
        }
    }

    /** Released reviewer feedback; the reviewer is anonymous to the applicant. */
    public record FeedbackInfo(int round, String reviewer, BigDecimal overallScore, Recommendation recommendation,
                               String comments, LocalDate submittedOn) {
    }

    /** Converts a Budget entity (with its items) to BudgetInfo. */
    public static BudgetInfo budget(Budget b) {
        return new BudgetInfo(b.getBudgetId(), b.getTotalAmount(), b.getCurrency(), b.getJustification(),
                b.getItems().stream().map(i -> new BudgetItemInfo(i.getItemId(), i.getCategory(), i.getDescription(),
                        i.getAmount(), i.getYearNo())).toList());
    }

    /** Converts a CoInvestigator entity to CoInvestigatorInfo. */
    public static CoInvestigatorInfo coInvestigator(CoInvestigator c) {
        return new CoInvestigatorInfo(c.getCoInvId(), c.getName(), c.getEmail(), c.getInstitution(), c.getRoleInProject());
    }

    /** Converts the endorsement, or null if there is none yet. */
    public static EndorsementInfo endorsement(MentorEndorsement e) {
        return e == null ? null : new EndorsementInfo(e.getEndorsed(), e.getComments(), e.getEndorsedOn(), e.getMentor().getName());
    }
}
