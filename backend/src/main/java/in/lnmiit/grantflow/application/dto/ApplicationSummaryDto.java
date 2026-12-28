/*
 * ======================================================================
 * FILE: ApplicationSummaryDto.java
 * DTO: one row of an application list (id, title, applicant, call, amount, date, status).
 * ======================================================================
 */
package in.lnmiit.grantflow.application.dto;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.common.enums.AppStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One row in an application list (FR-043 also uses this shape). */
public record ApplicationSummaryDto(String applicationId, String title, String applicantName, String department,
                                    String callId, String callTitle, BigDecimal requestedAmount,
                                    LocalDate submissionDate, AppStatus status, int reviewRound) {

    /** Converts an Application entity into a list row. */
    public static ApplicationSummaryDto from(Application a) {
        return new ApplicationSummaryDto(a.getApplicationId(), a.getTitle(), a.getApplicant().getName(),
                a.getApplicant().getDepartment(), a.getGrantCall().getCallId(), a.getGrantCall().getTitle(),
                a.getRequestedAmount(), a.getSubmissionDate(), a.getStatus(), a.getReviewRound());
    }
}
