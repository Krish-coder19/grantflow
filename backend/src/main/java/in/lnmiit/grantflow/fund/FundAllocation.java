/*
 * ======================================================================
 * FILE: FundAllocation.java
 * Entity: money sanctioned to one APPROVED application (table "fund_allocations").
 * Implements State Diagram 03: PENDING (create) -> APPROVED (approve) -> ACTIVE
 * (activate, first tranche paid) -> CLOSED (close).
 * Links: exactly one approving Decision, the FundPool it is paid from, the finance officer
 * who processed it, its Disbursements (composition) and UtilizationRecords.
 * validate() enforces BR-008: allocated amount > 0 and <= the approved amount.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import in.lnmiit.grantflow.auth.FinanceOfficer;
import in.lnmiit.grantflow.common.enums.AllocationStatus;
import in.lnmiit.grantflow.common.enums.DisbursementStatus;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.decision.Decision;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * A4 class 18 - FundAllocation. Sanctioned allocation to one approved application.
 * Transitions follow A5 State Diagram 03: PENDING -> APPROVED -> ACTIVE -> CLOSED.
 */
@Entity
@Table(name = "fund_allocations")
@Getter
@Setter
@NoArgsConstructor
public class FundAllocation {

    @Id
    @Column(length = 20)
    private String allocationId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal allocatedAmount;

    private LocalDate allocatedOn;

    @Column(length = 40)
    private String sanctionOrderNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AllocationStatus status = AllocationStatus.PENDING;

    @Column(length = 1000)
    private String remarks;

    /** S10: Decision [1] authorizes [0..1] FundAllocation. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "decision_id", unique = true)
    private Decision decision;

    /** A3: FundPool [1] ◇ finances [0..*] FundAllocation. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pool_id")
    private FundPool pool;

    /** S11: FinanceOfficer [1] processes [0..*] FundAllocation. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "processed_by")
    private FinanceOfficer processedBy;

    /** C5: paid in [1..*] Disbursement. */
    @OneToMany(mappedBy = "allocation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("trancheNo ASC")
    private List<Disbursement> disbursements = new ArrayList<>();

    @OneToMany(mappedBy = "allocation", cascade = CascadeType.ALL)
    @OrderBy("date ASC")
    private List<UtilizationRecord> utilizations = new ArrayList<>();

    /** + create() : void */
    public void create() {
        status = AllocationStatus.PENDING;
        allocatedOn = LocalDate.now();
    }

    /** + validate() : Boolean - amount positive and not above the approved amount (BR-008 / UC-011). */
    public Boolean validate() {
        return allocatedAmount != null && allocatedAmount.signum() > 0
                && decision.getApprovedAmount() != null
                && allocatedAmount.compareTo(decision.getApprovedAmount()) <= 0;
    }

    /** + approve() : void - PENDING -> APPROVED. Reserving and scheduling are orchestrated by FundService. */
    public void approve() {
        if (status != AllocationStatus.PENDING) {
            throw BusinessException.conflict("Only a pending allocation can be approved (current: " + status + ").");
        }
        if (!validate()) {
            throw BusinessException.badRequest("Allocation cannot exceed the approved amount.");
        }
        status = AllocationStatus.APPROVED;
    }

    /** + generateSanctionOrder() : File - here the sanction order number; the printable order is rendered by the UI. */
    public String generateSanctionOrder() {
        sanctionOrderNo = "SO/" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy")) + "/" + allocationId;
        return sanctionOrderNo;
    }

    /** First tranche released: APPROVED -> ACTIVE. */
    public void activate() {
        if (status == AllocationStatus.APPROVED) status = AllocationStatus.ACTIVE;
    }

    /** + close() : void */
    public void close() {
        status = AllocationStatus.CLOSED;
    }

    /** Total of all RELEASED tranches (money actually paid out so far). */
    public BigDecimal getReleasedAmount() {
        return disbursements.stream()
                .filter(d -> d.getStatus() == DisbursementStatus.RELEASED)
                .map(Disbursement::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Total of all utilization records (money the project has spent so far). */
    public BigDecimal getUtilizedAmount() {
        return utilizations.stream()
                .map(UtilizationRecord::getAmountUtilized)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
