/*
 * ======================================================================
 * FILE: AssignmentStatus.java
 * Enum of the states of a ReviewAssignment (State Diagram 02).
 * PENDING -> ACCEPTED -> COMPLETED, or PENDING/ACCEPTED -> DECLINED (conflict of interest).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** ReviewAssignment status (A4 §1.5, A5 State Diagram 02). */
public enum AssignmentStatus {
    /** Admin assigned the reviewer; reviewer has not responded yet. */
    PENDING,
    /** Reviewer accepted; can now save a draft review and submit it. */
    ACCEPTED,
    /** Final: reviewer declined / declared a conflict of interest; loses access to the application. */
    DECLINED,
    /** Final: review submitted. */
    COMPLETED
}
