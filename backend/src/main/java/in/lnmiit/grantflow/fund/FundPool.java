/*
 * ======================================================================
 * FILE: FundPool.java
 * Entity: a pot of money for one fiscal year/scheme (table "fund_pools"), e.g.
 * "Seed Grant FY 2026-27" with Rs. 12,50,000.
 * available balance = totalAmount - allocatedAmount. reserve() is called when an allocation
 * is approved (fails if not enough money); refund() gives back unpaid tranches on closure.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import in.lnmiit.grantflow.common.error.BusinessException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** A4 class 17 - FundPool. Pool of money per fiscal year / scheme from which grants are paid. */
@Entity
@Table(name = "fund_pools")
@Getter
@Setter
@NoArgsConstructor
public class FundPool {

    @Id
    @Column(length = 20)
    private String poolId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 20)
    private String fiscalYear;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal allocatedAmount = BigDecimal.ZERO;

    /** + getAvailableBalance() : Decimal */
    public BigDecimal getAvailableBalance() {
        return totalAmount.subtract(allocatedAmount);
    }

    /** + hasSufficientFunds(a : Decimal) : Boolean */
    public Boolean hasSufficientFunds(BigDecimal a) {
        return a != null && getAvailableBalance().compareTo(a) >= 0;
    }

    /** + reserve(a : Decimal) : void - pool allocatedAmount updated (A3 aggregation). */
    public void reserve(BigDecimal a) {
        if (!hasSufficientFunds(a)) {
            throw BusinessException.badRequest("Insufficient available balance in selected fund pool.");
        }
        allocatedAmount = allocatedAmount.add(a);
    }

    /** + refund(a : Decimal) : void - returns unreleased money when a grant is closed. */
    public void refund(BigDecimal a) {
        allocatedAmount = allocatedAmount.subtract(a).max(BigDecimal.ZERO);
    }
}
