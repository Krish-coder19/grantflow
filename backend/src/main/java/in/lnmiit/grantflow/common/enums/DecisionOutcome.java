/*
 * ======================================================================
 * FILE: DecisionOutcome.java
 * Enum: the admin's decision on an application (Decision.outcome).
 * APPROVED -> app APPROVED, REJECTED -> app REJECTED, REVISE -> app REVISION_REQUESTED.
 * The mapping is done in Decision.finalizeDecision().
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Administrator decision outcome (A4 §1.5). */
public enum DecisionOutcome {
    APPROVED,
    REJECTED,
    REVISE
}
