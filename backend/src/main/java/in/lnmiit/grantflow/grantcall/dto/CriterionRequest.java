/*
 * ======================================================================
 * FILE: CriterionRequest.java
 * DTO: JSON body to create/edit a criterion (max score 1-100, weightage 0.01-100).
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Criterion form data. */
public record CriterionRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String description,
        @Min(1) @Max(100) int maxScore,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax("100") BigDecimal weightage) {
}
