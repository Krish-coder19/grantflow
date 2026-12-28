/*
 * ======================================================================
 * FILE: FinalReportRequest.java
 * DTO: JSON body for submitting the final report (summary, outcomes, optional documentId).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** FR-035 final project report; documentId optionally links an uploaded FINAL_REPORT document. */
public record FinalReportRequest(@NotBlank @Size(max = 4000) String summary, @Size(max = 4000) String outcomes,
                                 String documentId) {
}
