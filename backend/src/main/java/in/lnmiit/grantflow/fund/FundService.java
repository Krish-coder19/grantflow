/*
 * ======================================================================
 * FILE: FundService.java
 * Business logic for money (component IFund; UC-011 allocate, UC-012 disburse,
 * UC-013 utilization). All write methods are FINANCE-only (@PreAuthorize).
 * ALLOCATION FLOW:
 *   allocate(): app must be APPROVED -> checkAmount (<= approved amount, <= call limit,
 *               pool has enough balance) -> PENDING allocation.
 *   approve():  tranche amounts must add up exactly to the allocation -> status APPROVED,
 *               Disbursements created, sanction order number, pool.reserve(), app
 *               FUND_ALLOCATED, applicant notified, audit log.
 *   release():  pays one tranche via PaymentGateway (stub), allocation ACTIVE, app
 *               IN_PROGRESS after the first tranche, applicant notified.
 *   recordUtilization(): total spent can never exceed the allocated amount (BR-008).
 *   closeAllocation(): on grant closure, cancels unpaid tranches and refunds the pool.
 * All of this is @Transactional: if any step fails, nothing is saved.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationAccess;
import in.lnmiit.grantflow.application.ApplicationRepository;
import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.FinanceOfficer;
import in.lnmiit.grantflow.auth.FinanceOfficerRepository;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.*;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.decision.Decision;
import in.lnmiit.grantflow.decision.DecisionRepository;
import in.lnmiit.grantflow.fund.dto.*;
import in.lnmiit.grantflow.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * IFund - UC-011 Allocate Funds, UC-012 Record Disbursement, UC-013 Record Fund Utilization
 * (FR-026..030, FR-042, BR-007..009, BR-013). Follows the A5 UC-011 collaboration diagram.
 */
@Service
@RequiredArgsConstructor
public class FundService {

    private static final EnumSet<AllocationStatus> SPENDABLE = EnumSet.of(AllocationStatus.APPROVED, AllocationStatus.ACTIVE);

    private final FundPoolRepository pools;
    private final FundAllocationRepository allocations;
    private final DisbursementRepository disbursements;
    private final UtilizationRecordRepository utilizations;
    private final DecisionRepository decisions;
    private final ApplicationRepository applications;
    private final ApplicationAccess access;
    private final FinanceOfficerRepository officers;
    private final PaymentGateway paymentGateway;
    private final NotificationService notifications;
    private final AuditService audit;
    private final IdGenerator ids;

    // ------------------------------------------------------------------ pools

    /** All fund pools (finance, admin and management can view). */
    @PreAuthorize("hasAnyRole('FINANCE','ADMIN','MANAGEMENT')")
    @Transactional(readOnly = true)
    public List<PoolDto> listPools() {
        return pools.findAllByOrderByFiscalYearDescNameAsc().stream().map(PoolDto::from).toList();
    }

    /** Creates a new fund pool (id like POOL-02) and audit-logs it. */
    @PreAuthorize("hasRole('FINANCE')")
    @Transactional
    public PoolDto createPool(PoolRequest req, AuthUser u) {
        FundPool p = new FundPool();
        p.setPoolId(ids.next("POOL", false, 2));
        p.setName(req.name().trim());
        p.setFiscalYear(req.fiscalYear().trim());
        p.setTotalAmount(req.totalAmount());
        pools.save(p);
        audit.log("POOL_CREATED", "FundPool", p.getPoolId(), u.userId(), "total=" + p.getTotalAmount());
        return PoolDto.from(p);
    }

    /** Edits a pool; the new total may not be less than what is already allocated. */
    @PreAuthorize("hasRole('FINANCE')")
    @Transactional
    public PoolDto updatePool(String poolId, PoolRequest req, AuthUser u) {
        FundPool p = pool(poolId);
        if (req.totalAmount().compareTo(p.getAllocatedAmount()) < 0) {
            throw BusinessException.badRequest("Total amount cannot be less than the amount already allocated.");
        }
        p.setName(req.name().trim());
        p.setFiscalYear(req.fiscalYear().trim());
        p.setTotalAmount(req.totalAmount());
        audit.log("POOL_UPDATED", "FundPool", poolId, u.userId(), "total=" + p.getTotalAmount());
        return PoolDto.from(p);
    }

    // ------------------------------------------------------------------ UC-011 allocate

    /** UC-011 step 1 - approved applications awaiting fund allocation (Finance user view, 11.5). */
    @PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
    @Transactional(readOnly = true)
    public List<AwaitingAllocationDto> awaitingAllocation() {
        return applications.findByStatus(AppStatus.APPROVED).stream()
                .map(a -> {
                    Decision d = approvedDecision(a);
                    String pending = allocations.findByDecision_DecisionId(d.getDecisionId())
                            .map(FundAllocation::getAllocationId).orElse(null);
                    return new AwaitingAllocationDto(a.getApplicationId(), a.getTitle(), a.getApplicant().getName(),
                            a.getGrantCall().getTitle(), d.getDecisionId(), d.getApprovedAmount(), d.getDecidedOn(), pending);
                }).toList();
    }

    /**
     * FinanceOfficer.allocateFunds(d, p) - messages 1 to 3.1: isApproved(), verifyFundAvailability(),
     * create() and validate(). The allocation stays PENDING until approve() (State Diagram 03).
     */
    @PreAuthorize("hasRole('FINANCE')")
    @Transactional
    public AllocationDto allocate(AllocationRequest req, AuthUser u) {
        Application app = access.load(req.applicationId());
        if (app.getStatus() != AppStatus.APPROVED) { // UC-011 alternative flow
            throw BusinessException.conflict("Funds can be allocated only to an application with APPROVED status.");
        }
        Decision d = approvedDecision(app); // 1: isApproved() - BR-007
        FundPool p = pool(req.poolId());
        checkAmount(req.amount(), d, app, p);

        FundAllocation f = allocations.findByDecision_DecisionId(d.getDecisionId()).orElse(null);
        if (f != null && f.getStatus() != AllocationStatus.PENDING) {
            throw BusinessException.conflict("Funds have already been allocated for this application.");
        }
        if (f == null) {
            f = new FundAllocation();
            f.setAllocationId(ids.next("ALLOC"));
            f.setDecision(d); // S10
        }
        f.setPool(p);
        f.setProcessedBy(officer(u)); // S11
        f.setAllocatedAmount(req.amount());
        f.setRemarks(req.remarks());
        f.create();
        if (!f.validate()) { // 3.1 validate() - BR-008
            throw BusinessException.badRequest("Allocation cannot exceed the approved amount.");
        }
        allocations.save(f);
        return AllocationDto.from(f);
    }

    /**
     * FundAllocation.approve() - messages 4 to 4.3, 6 and 7: approve, schedule tranches, generate the sanction
     * order, reserve the pool amount, set the application to FUND_ALLOCATED and notify the applicant.
     */
    @PreAuthorize("hasRole('FINANCE')")
    @Transactional
    public AllocationDto approve(String allocationId, ApproveAllocationRequest req, AuthUser u) {
        FundAllocation f = allocation(allocationId);
        Application app = f.getDecision().getApplication();
        checkAmount(f.getAllocatedAmount(), f.getDecision(), app, f.getPool());

        BigDecimal scheduled = req.tranches().stream().map(ApproveAllocationRequest.Tranche::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (scheduled.compareTo(f.getAllocatedAmount()) != 0) {
            throw BusinessException.badRequest("The tranche amounts must add up to the allocated amount ("
                    + f.getAllocatedAmount().toPlainString() + ").");
        }

        f.approve();                                   // 4 approve()
        int no = 1;
        for (ApproveAllocationRequest.Tranche t : req.tranches()) {
            Disbursement d = new Disbursement();       // 4.1 schedule() «create» (C5)
            d.setDisbursementId(ids.next("DIS"));
            d.setTrancheNo(no++);
            d.setAmount(t.amount());
            d.setScheduledDate(t.scheduledDate());
            d.setAllocation(f);
            d.schedule();
            f.getDisbursements().add(d);
        }
        f.generateSanctionOrder();                     // 4.2
        f.getPool().reserve(f.getAllocatedAmount());   // 4.3 reserve(amt) (A3)
        f.setProcessedBy(officer(u));
        app.updateStatus(AppStatus.FUND_ALLOCATED);    // 6 updateStatus(FUND_ALLOCATED)
        notifications.notify(app.getApplicant(), NotificationType.FUNDS_ALLOCATED, // 7 send() «create» (D3)
                "Funds of Rs. " + f.getAllocatedAmount().toPlainString() + " were allocated to " + app.getApplicationId()
                        + " in " + f.getDisbursements().size() + " tranche(s). Sanction order " + f.getSanctionOrderNo() + ".",
                app.getApplicationId());
        audit.log("FUNDS_ALLOCATED", "FundAllocation", f.getAllocationId(), u.userId(),
                "application=" + app.getApplicationId() + " amount=" + f.getAllocatedAmount() + " pool=" + f.getPool().getPoolId());
        return AllocationDto.from(f);
    }

    // ------------------------------------------------------------------ UC-012 disbursement

    /** FinanceOfficer.releaseDisbursement(d) - messages 5 / 5.1 (external ERP call hidden in IPayment). */
    @PreAuthorize("hasRole('FINANCE')")
    @Transactional
    public AllocationDto release(String disbursementId, AuthUser u) {
        Disbursement d = disbursements.findById(disbursementId)
                .orElseThrow(() -> BusinessException.notFound("Disbursement", disbursementId));
        FundAllocation f = d.getAllocation();
        if (!SPENDABLE.contains(f.getStatus())) { // US-011 AC-01
            throw BusinessException.conflict("Funds can be disbursed only against an approved allocation.");
        }
        Application app = f.getDecision().getApplication();
        String ref = paymentGateway.release(d.getDisbursementId(), app.getApplicationId(), d.getAmount());
        d.release(ref, officer(u));
        f.activate();
        if (app.getStatus() == AppStatus.FUND_ALLOCATED) {
            app.updateStatus(AppStatus.IN_PROGRESS); // State Diagram 01: release() first tranche
        }
        notifications.notify(app.getApplicant(), NotificationType.FUNDS_DISBURSED, // FR-042
                "Tranche " + d.getTrancheNo() + " of Rs. " + d.getAmount().toPlainString() + " was disbursed for "
                        + app.getApplicationId() + " (ref " + ref + ").", app.getApplicationId());
        audit.log("TRANCHE_RELEASED", "Disbursement", d.getDisbursementId(), u.userId(),
                "amount=" + d.getAmount() + " ref=" + ref);
        return AllocationDto.from(f);
    }

    // ------------------------------------------------------------------ UC-013 utilization

    /** FR-028 / FR-029 / BR-008 / BR-009 - only finance records utilization and it cannot exceed the allocation. */
    @PreAuthorize("hasRole('FINANCE')")
    @Transactional
    public AllocationDto recordUtilization(String allocationId, UtilizationRequest req, AuthUser u) {
        FundAllocation f = allocation(allocationId);
        if (!SPENDABLE.contains(f.getStatus())) {
            throw BusinessException.conflict("Utilization can be recorded only for an approved, open allocation.");
        }
        if (f.getUtilizedAmount().add(req.amount()).compareTo(f.getAllocatedAmount()) > 0) {
            throw BusinessException.badRequest("Recorded utilization cannot exceed the allocated amount. Remaining: Rs. "
                    + f.getAllocatedAmount().subtract(f.getUtilizedAmount()).toPlainString() + ".");
        }
        UtilizationRecord r = new UtilizationRecord();
        r.setRecordId(ids.next("UTL"));
        r.setAmountUtilized(req.amount());
        r.setDescription(req.description().trim());
        r.setDate(req.date());
        r.setRecordedBy(officer(u));
        r.setAllocation(f);
        f.getUtilizations().add(utilizations.save(r)); // add the managed copy returned by save() (assigned id -> merge)
        audit.log("UTILIZATION_RECORDED", "FundAllocation", allocationId, u.userId(), "amount=" + req.amount());
        return AllocationDto.from(f);
    }

    // ------------------------------------------------------------------ views

    /** All allocations (finance, admin, management). */
    @PreAuthorize("hasAnyRole('FINANCE','ADMIN','MANAGEMENT')")
    @Transactional(readOnly = true)
    public List<AllocationDto> listAllocations() {
        return allocations.findAllByOrderByAllocatedOnDesc().stream().map(AllocationDto::from).toList();
    }

    /** One allocation with its tranches and utilization records. */
    @PreAuthorize("hasAnyRole('FINANCE','ADMIN','MANAGEMENT')")
    @Transactional(readOnly = true)
    public AllocationDto getAllocation(String allocationId) {
        return AllocationDto.from(allocation(allocationId));
    }

    /** FR-030 - the applicant (and staff) can see disbursement and utilization status of a grant. */
    @Transactional(readOnly = true)
    public Optional<AllocationDto> fundStatus(String applicationId, AuthUser u) {
        Application app = access.loadForView(applicationId, u);
        if (u.is(UserRole.REVIEWER) || u.is(UserRole.MENTOR)) {
            throw BusinessException.forbidden("Financial information is visible only to the applicant and authorised staff.");
        }
        return allocations.findByDecision_Application_ApplicationId(app.getApplicationId()).map(AllocationDto::from);
    }

    // ------------------------------------------------------------------ helpers

    /** Shared checks: BR-008 (≤ approved), BR-013 (≤ call limit), pool balance (verifyFundAvailability). */
    private void checkAmount(BigDecimal amount, Decision d, Application app, FundPool p) {
        if (amount.compareTo(d.getApprovedAmount()) > 0) {
            throw BusinessException.badRequest("Allocation cannot exceed the approved amount (Rs. "
                    + d.getApprovedAmount().toPlainString() + ").");
        }
        if (amount.compareTo(app.getGrantCall().getMaxGrantAmount()) > 0) {
            throw BusinessException.badRequest("Allocation cannot exceed the grant call limit.");
        }
        if (!p.hasSufficientFunds(amount)) { // 2 / 2.1 verifyFundAvailability -> hasSufficientFunds
            throw BusinessException.badRequest("Insufficient available balance in selected fund pool. Available: Rs. "
                    + p.getAvailableBalance().toPlainString() + ".");
        }
    }

    /** The latest APPROVED decision of the application, or 409 if it was never approved (BR-007). */
    private Decision approvedDecision(Application app) {
        return decisions.findFirstByApplication_ApplicationIdAndOutcomeOrderByDecidedOnDescDecisionIdDesc(
                        app.getApplicationId(), DecisionOutcome.APPROVED)
                .filter(Decision::isApproved)
                .orElseThrow(() -> BusinessException.conflict("Funds can be allocated only to an approved application."));
    }

    /** Loads a fund pool or throws 404. */
    private FundPool pool(String poolId) {
        return pools.findById(poolId).orElseThrow(() -> BusinessException.notFound("Fund pool", poolId));
    }

    /** Loads an allocation or throws 404. */
    private FundAllocation allocation(String id) {
        return allocations.findById(id).orElseThrow(() -> BusinessException.notFound("Allocation", id));
    }

    /** The logged-in user as a FinanceOfficer entity (403 if not finance). */
    private FinanceOfficer officer(AuthUser u) {
        return officers.findById(u.userId()).orElseThrow(() -> BusinessException.forbidden("Only finance users can do this."));
    }

    /** Used at grant closure: cancel unreleased tranches and return their money to the pool. */
    @Transactional
    public void closeAllocation(Application app, AuthUser u) {
        allocations.findByDecision_Application_ApplicationId(app.getApplicationId()).ifPresent(f -> {
            BigDecimal unreleased = BigDecimal.ZERO;
            for (Disbursement d : f.getDisbursements()) {
                if (d.getStatus() == DisbursementStatus.SCHEDULED) {
                    d.cancel();
                    unreleased = unreleased.add(d.getAmount());
                }
            }
            if (unreleased.signum() > 0) f.getPool().refund(unreleased);
            f.close();
            audit.log("ALLOCATION_CLOSED", "FundAllocation", f.getAllocationId(), u.userId(),
                    "refunded=" + unreleased + " on " + LocalDate.now());
        });
    }
}
