/*
 * ======================================================================
 * FILE: CommentRequest.java
 * DTO: { "comments": "..." } - comment on a progress update.
 * ======================================================================
 */
package in.lnmiit.grantflow.progress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Reviewer/admin comment text. */
public record CommentRequest(@NotBlank(message = "comments are required") @Size(max = 2000) String comments) {
}
