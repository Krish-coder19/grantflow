/*
 * ======================================================================
 * FILE: MilestoneRequest.java
 * DTO: JSON body to add/edit a milestone (title, description, target date).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Milestone form data. */
public record MilestoneRequest(@NotBlank @Size(max = 200) String title, @Size(max = 1000) String description,
                               @NotNull LocalDate targetDate) {
}
