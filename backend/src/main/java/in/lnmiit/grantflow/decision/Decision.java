/*
 * ======================================================================
 * FILE: Decision.java
 * Entity: an admin's funding decision on an application (table "decisions"):
 * outcome APPROVED / REJECTED / REVISE, approved amount, remarks, date, who decided.
 * Every decision is kept (an application can have REVISE first, APPROVED later), which is
 * the approval record of FR-025.
 * record() enforces: approval needs an amount > 0; rejection/revision needs remarks (BR-006).
 * finalizeDecision() moves the application to the matching status.
 * ======================================================================
 */
package in.lnmiit.grantflow.decision;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.auth.GrantAdministrator;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.DecisionOutcome;
import in.lnmiit.grantflow.common.error.BusinessException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A4 class 16 - Decision. Funding decision with approved amount (FR-020..025).
 * An application may have several decisions over time (e.g. REVISE then APPROVED); every one is kept
 * as the approval record required by FR-025. Only APPROVED / REJECTED are final.
 */
@Entity
@Table(name = "decisions")
@Getter
@Setter
@NoArgsConstructor
public class Decision {

    @Id
    @Column(length = 20)
    private String decisionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DecisionOutcome outcome;

    @Column(precision = 14, scale = 2)
    private BigDecimal approvedAmount;

    /** Reason / comments - mandatory for REJECTED (BR-006) and REVISE. */
    @Column(length = 2000)
    private String remarks;

    @Column(nullable = false)
    private LocalDate decidedOn;

    /** S8: Application [1] results in Decision. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    /** S9: GrantAdministrator [1] records [0..*] Decision (decision-maker, FR-025). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "decided_by")
    private GrantAdministrator decidedBy;

    /** + record() : void - validates the decision's own rules before it is stored. */
    public void record() {
        if (outcome == DecisionOutcome.APPROVED) {
            if (approvedAmount == null || approvedAmount.signum() <= 0) {
                throw BusinessException.badRequest("Approved amount is required for an approval.");
            }
        } else {
            approvedAmount = null;
            if (remarks == null || remarks.isBlank()) {
                throw BusinessException.badRequest(outcome == DecisionOutcome.REJECTED
                        ? "A rejection must include a documented reason."
                        : "Comments for the applicant are required when requesting a revision.");
            }
        }
        decidedOn = LocalDate.now();
    }

    /** + isApproved() : Boolean */
    public Boolean isApproved() {
        return outcome == DecisionOutcome.APPROVED;
    }

    /** + finalizeDecision() : void - applies the outcome to the application status. */
    public void finalizeDecision() {
        application.updateStatus(switch (outcome) {
            case APPROVED -> AppStatus.APPROVED;
            case REJECTED -> AppStatus.REJECTED;
            case REVISE -> AppStatus.REVISION_REQUESTED;
        });
    }
}
