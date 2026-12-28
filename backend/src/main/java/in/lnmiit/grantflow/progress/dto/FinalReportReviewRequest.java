/*
 * ======================================================================
 * FILE: FinalReportReviewRequest.java
 * DTO: JSON body for the admin's final report review (accepted true/false, remarks).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** FR-036 accept the final report or ask for a revision. */
public record FinalReportReviewRequest(@NotNull Boolean accepted, @Size(max = 2000) String remarks) {
}
