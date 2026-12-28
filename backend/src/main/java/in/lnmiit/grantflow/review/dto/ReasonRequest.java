/*
 * ======================================================================
 * FILE: ReasonRequest.java
 * DTO: { "reason": "..." } - required reason when a reviewer declines / declares a conflict.
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Decline reason. */
public record ReasonRequest(@NotBlank(message = "please give a reason") @Size(max = 1000) String reason) {
}
