/*
 * ======================================================================
 * FILE: FinalReportStatus.java
 * Enum: status of the project's final report. Only an ACCEPTED final report allows the
 * admin to close the grant (BR-011, ProgressService.closeGrant()).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Final report status (added for FR-035/036). */
public enum FinalReportStatus {
    SUBMITTED,
    ACCEPTED,
    REVISION_REQUIRED
}
