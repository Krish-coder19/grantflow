/*
 * ======================================================================
 * FILE: CallStatus.java
 * Enum: status of a GrantCall. DRAFT (not visible to applicants) -> OPEN -> CLOSED.
 * Changed by GrantCallService.open()/close(). GrantCall.isOpen() also checks the dates.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** GrantCall status (A4 §1.5). */
public enum CallStatus {
    DRAFT,
    OPEN,
    CLOSED
}
