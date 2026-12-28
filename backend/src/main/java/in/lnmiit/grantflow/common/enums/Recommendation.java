/*
 * ======================================================================
 * FILE: Recommendation.java
 * Enum: the reviewer's recommendation inside a Review. It only advises the admin;
 * the real outcome is the admin's DecisionOutcome.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Reviewer recommendation (A4 §1.5). */
public enum Recommendation {
    APPROVE,
    REJECT,
    REVISE
}
