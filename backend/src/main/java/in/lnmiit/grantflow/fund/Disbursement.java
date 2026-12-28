/*
 * ======================================================================
 * FILE: Disbursement.java
 * Entity: one tranche (instalment) of a fund allocation (table "disbursements"), e.g.
 * "tranche 1: Rs. 2,10,000 on 01-Dec". Created SCHEDULED when finance approves the
 * allocation; release() marks it RELEASED with a transaction reference; cancel() is used
 * when a grant closes before the tranche was paid. A released tranche can't be cancelled.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import in.lnmiit.grantflow.auth.FinanceOfficer;
import in.lnmiit.grantflow.common.enums.DisbursementStatus;
import in.lnmiit.grantflow.common.error.BusinessException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A4 class 19 - Disbursement. One tranche (instalment) of an allocation (C5). */
@Entity
@Table(name = "disbursements")
@Getter
@Setter
@NoArgsConstructor
public class Disbursement {

    @Id
    @Column(length = 20)
    private String disbursementId;

    @Column(nullable = false)
    private int trancheNo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate scheduledDate;

    private LocalDate releasedOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DisbursementStatus status = DisbursementStatus.SCHEDULED;

    @Column(length = 60)
    private String transactionRef;

    /** A2 §16 / US-011 AC-03: the recording user. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by")
    private FinanceOfficer recordedBy;

    /** C5: FundAllocation [1] ◆ paid in [1..*] Disbursement. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "allocation_id")
    private FundAllocation allocation;

    /** + schedule() : void */
    public void schedule() {
        status = DisbursementStatus.SCHEDULED;
    }

    /** + release() : void - the external ERP/payment call is made by FundService through IPayment. */
    public void release(String transactionRef, FinanceOfficer by) {
        if (status != DisbursementStatus.SCHEDULED) {
            throw BusinessException.conflict("Only a scheduled tranche can be released (current: " + status + ").");
        }
        this.status = DisbursementStatus.RELEASED;
        this.releasedOn = LocalDate.now();
        this.transactionRef = transactionRef;
        this.recordedBy = by;
    }

    /** + cancel() : void */
    public void cancel() {
        if (status == DisbursementStatus.RELEASED) {
            throw BusinessException.conflict("A released tranche cannot be cancelled.");
        }
        status = DisbursementStatus.CANCELLED;
    }
}
