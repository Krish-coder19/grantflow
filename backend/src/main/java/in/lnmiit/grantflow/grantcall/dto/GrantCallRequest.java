/*
 * ======================================================================
 * FILE: GrantCallRequest.java
 * DTO: JSON body to create/edit a grant call (admin "Grant Calls" form). Bean
 * Validation checks required fields; GrantCallService checks openDate <= closeDate.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall.dto;

import in.lnmiit.grantflow.common.enums.EligibilityScope;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** FR-006 / UC-019 grant call fields. */
public record GrantCallRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @NotNull LocalDate openDate,
        @NotNull LocalDate closeDate,
        @NotNull @DecimalMin(value = "1") BigDecimal maxGrantAmount,
        @Min(1) @Max(60) int maxDurationMonths,
        @Size(max = 2000) String eligibilityCriteria,
        @NotNull EligibilityScope eligibleApplicants,
        @NotEmpty(message = "select at least one evaluation criterion") List<String> criterionIds) {
}
