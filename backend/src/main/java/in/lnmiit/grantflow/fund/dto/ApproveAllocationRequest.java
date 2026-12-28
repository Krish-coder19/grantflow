/*
 * ======================================================================
 * FILE: ApproveAllocationRequest.java
 * DTO: JSON body of POST /api/allocations/{id}/approve - the list of tranches
 * (amount + scheduled date). Their sum must equal the allocated amount.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Installment schedule (FR-027) entered when the allocation is approved. */
public record ApproveAllocationRequest(@NotEmpty(message = "add at least one tranche") @Valid List<Tranche> tranches) {

    /** One planned instalment. */
    public record Tranche(@NotNull @DecimalMin(value = "0.01") BigDecimal amount, @NotNull LocalDate scheduledDate) {
    }
}
