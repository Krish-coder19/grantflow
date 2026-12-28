/*
 * ======================================================================
 * FILE: AppStatus.java
 * Enum of every status an Application can be in (State Diagram 01).
 * The allowed moves between these values are defined in Application.TRANSITIONS;
 * Application.updateStatus() rejects any other move with HTTP 409.
 * To add a new status: add it here AND add its transitions in Application.TRANSITIONS.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Application status, the A2 grant life-cycle (A4 §1.5, A5 State Diagram 01). */
public enum AppStatus {
    /** Created by the applicant, still editable, not visible to reviewers. */
    DRAFT,
    /** Submitted before the deadline; waiting for the admin to assign reviewers. */
    SUBMITTED,
    /** At least one reviewer assigned; reviews in progress. */
    UNDER_REVIEW,
    /** Admin asked for changes (decision REVISE); applicant can edit again. */
    REVISION_REQUESTED,
    /** Revised version sent back; a new review round starts. */
    RESUBMITTED,
    /** Admin approved it with an approved amount; waiting for finance. */
    APPROVED,
    /** Final: admin rejected it (a reason is mandatory, BR-006). */
    REJECTED,
    /** Finance approved the allocation and scheduled tranches. */
    FUND_ALLOCATED,
    /** First tranche released; project running (progress updates allowed). */
    IN_PROGRESS,
    /** Final: grant closed after the final report was accepted (BR-011). */
    CLOSED,
    /** Final: applicant withdrew before a final decision (FR-024). */
    WITHDRAWN
}
