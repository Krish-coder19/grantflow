/*
 * ======================================================================
 * FILE: AllocationStatus.java
 * Enum of the states of a FundAllocation (State Diagram 03):
 * PENDING -> APPROVED -> ACTIVE -> CLOSED.
 * Used by FundAllocation and FundService. Stored as text in the DB (EnumType.STRING),
 * so adding a new value is safe, but renaming one breaks existing rows.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** FundAllocation status (A4 §1.5, A5 State Diagram 03). */
public enum AllocationStatus {
    /** Created by FundService.allocate(); amount checked but money not yet reserved. */
    PENDING,
    /** FundService.approve(): tranches scheduled, sanction order generated, pool amount reserved. */
    APPROVED,
    /** First tranche released (FundAllocation.activate()). */
    ACTIVE,
    /** Grant closed; unreleased tranches cancelled and refunded to the pool. */
    CLOSED
}
