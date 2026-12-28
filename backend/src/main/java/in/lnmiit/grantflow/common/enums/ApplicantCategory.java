/*
 * ======================================================================
 * FILE: ApplicantCategory.java
 * Enum: what kind of applicant a user is. Used by GrantCall.checkEligibility()
 * together with EligibilityScope (e.g. a STUDENTS_ONLY call rejects FACULTY).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Who an applicant is (added: A1/A2 say students/researchers, A4 says faculty). */
public enum ApplicantCategory {
    FACULTY,
    STUDENT,
    RESEARCHER
}
