/*
 * ======================================================================
 * FILE: DocType.java
 * Enum: type of an uploaded Document. A PROPOSAL document is mandatory before
 * submission (checked in Application.validationErrors()).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Document type (A4 §1.5) + FINAL_REPORT, PROGRESS_REPORT, OTHER for FR-032/035. */
public enum DocType {
    PROPOSAL,
    CV,
    BUDGET_JUSTIFICATION,
    ETHICS,
    PROGRESS_REPORT,
    FINAL_REPORT,
    OTHER
}
