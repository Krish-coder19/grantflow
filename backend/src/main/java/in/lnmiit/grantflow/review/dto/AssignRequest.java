/*
 * ======================================================================
 * FILE: AssignRequest.java
 * DTO: JSON body of POST /api/applications/{id}/assignments - reviewer id and due date
 * (@FutureOrPresent: the due date cannot be in the past).
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** FR-014 GrantAdministrator.assignReviewer(app, r, due). */
public record AssignRequest(@NotBlank String reviewerId, @NotNull @FutureOrPresent LocalDate dueDate) {
}
