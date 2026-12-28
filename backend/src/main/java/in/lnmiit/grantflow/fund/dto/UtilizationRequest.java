/*
 * ======================================================================
 * FILE: UtilizationRequest.java
 * DTO: JSON body of POST /api/allocations/{id}/utilizations - amount, description and
 * date (date cannot be in the future, @PastOrPresent).
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** FR-028 fund utilization entry. */
public record UtilizationRequest(@NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                                 @NotBlank @Size(max = 500) String description,
                                 @NotNull @PastOrPresent LocalDate date) {
}
