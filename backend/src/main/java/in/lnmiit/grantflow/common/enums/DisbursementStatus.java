/*
 * ======================================================================
 * FILE: DisbursementStatus.java
 * Enum: status of one tranche (Disbursement). SCHEDULED when the allocation is approved,
 * RELEASED when finance pays it, CANCELLED if the grant closes before it is paid.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Disbursement (tranche) status (A4 §1.5). */
public enum DisbursementStatus {
    SCHEDULED,
    RELEASED,
    CANCELLED
}
