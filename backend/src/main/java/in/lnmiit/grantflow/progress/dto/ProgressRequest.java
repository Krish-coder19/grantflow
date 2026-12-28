/*
 * ======================================================================
 * FILE: ProgressRequest.java
 * DTO: JSON body of a progress update (text, optional milestoneId, and whether that
 * milestone is now achieved).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** FR-032 periodic progress update, optionally reporting on a milestone. */
public record ProgressRequest(@NotBlank @Size(max = 4000) String description, String milestoneId,
                              Boolean milestoneAchieved) {
}
