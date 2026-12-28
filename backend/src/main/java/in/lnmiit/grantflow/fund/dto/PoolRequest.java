/*
 * ======================================================================
 * FILE: PoolRequest.java
 * DTO: JSON body to create/edit a fund pool.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Fund pool form data. */
public record PoolRequest(@NotBlank @Size(max = 160) String name, @NotBlank @Size(max = 20) String fiscalYear,
                          @NotNull @DecimalMin("1") BigDecimal totalAmount) {
}
