/*
 * ======================================================================
 * FILE: ReviewStatus.java
 * Enum: a Review is DRAFT while the reviewer is still filling it (not counted) and
 * SUBMITTED once sent (counted for BR-004 and the consolidated view).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Review status (A4 §1.5). */
public enum ReviewStatus {
    DRAFT,
    SUBMITTED
}
