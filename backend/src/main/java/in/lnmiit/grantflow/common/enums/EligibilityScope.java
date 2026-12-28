/*
 * ======================================================================
 * FILE: EligibilityScope.java
 * Enum: which applicant categories a GrantCall accepts. Used in GrantCall.checkEligibility().
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Which applicant categories a GrantCall accepts (added for GrantCall.checkEligibility). */
public enum EligibilityScope {
    ALL,
    FACULTY_ONLY,
    STUDENTS_ONLY
}
