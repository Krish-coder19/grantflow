/*
 * ======================================================================
 * FILE: AllocationRequest.java
 * DTO: JSON body of POST /api/allocations - which application, which pool, amount, remarks.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** UC-011 steps 4-6: allocate an amount from a pool (creates / updates a PENDING allocation). */
public record AllocationRequest(@NotBlank String applicationId, @NotBlank String poolId,
                                @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                                @Size(max = 1000) String remarks) {
}
