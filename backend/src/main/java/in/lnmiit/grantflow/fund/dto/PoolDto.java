/*
 * ======================================================================
 * FILE: PoolDto.java
 * DTO: a fund pool with its total, allocated and available balance.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import in.lnmiit.grantflow.fund.FundPool;

import java.math.BigDecimal;

/** Fund pool data for screens. */
public record PoolDto(String poolId, String name, String fiscalYear, BigDecimal totalAmount, BigDecimal allocatedAmount,
                      BigDecimal availableBalance) {

    /** Converts a FundPool entity to the DTO. */
    public static PoolDto from(FundPool p) {
        return new PoolDto(p.getPoolId(), p.getName(), p.getFiscalYear(), p.getTotalAmount(), p.getAllocatedAmount(),
                p.getAvailableBalance());
    }
}
