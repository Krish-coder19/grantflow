/*
 * ======================================================================
 * FILE: AllocationDto.java
 * DTO: full fund status of one allocation for the UI (FR-030) - amounts (approved,
 * allocated, released, utilized, remaining), pool, tranches and utilization records.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import in.lnmiit.grantflow.common.enums.AllocationStatus;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.DisbursementStatus;
import in.lnmiit.grantflow.fund.Disbursement;
import in.lnmiit.grantflow.fund.FundAllocation;
import in.lnmiit.grantflow.fund.UtilizationRecord;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** FR-030 fund status view: allocation, tranches and utilization. */
public record AllocationDto(String allocationId, String applicationId, String applicationTitle, AppStatus applicationStatus,
                            String applicantName, String decisionId, BigDecimal approvedAmount,
                            BigDecimal allocatedAmount, LocalDate allocatedOn, String sanctionOrderNo,
                            AllocationStatus status, String remarks, String poolId, String poolName,
                            String processedBy, BigDecimal releasedAmount, BigDecimal utilizedAmount,
                            BigDecimal remainingAmount, List<DisbursementDto> disbursements,
                            List<UtilizationDto> utilizations) {

    /** One tranche as shown in the schedule. */
    public record DisbursementDto(String disbursementId, int trancheNo, BigDecimal amount, LocalDate scheduledDate,
                                  LocalDate releasedOn, DisbursementStatus status, String transactionRef, String recordedBy) {
        /** Converts a Disbursement entity to the DTO. */
        static DisbursementDto from(Disbursement d) {
            return new DisbursementDto(d.getDisbursementId(), d.getTrancheNo(), d.getAmount(), d.getScheduledDate(),
                    d.getReleasedOn(), d.getStatus(), d.getTransactionRef(),
                    d.getRecordedBy() == null ? null : d.getRecordedBy().getName());
        }
    }

    /** One utilization (spending) entry. */
    public record UtilizationDto(String recordId, BigDecimal amountUtilized, String description, LocalDate date,
                                 String recordedBy) {
        /** Converts a UtilizationRecord entity to the DTO. */
        static UtilizationDto from(UtilizationRecord u) {
            return new UtilizationDto(u.getRecordId(), u.getAmountUtilized(), u.getDescription(), u.getDate(),
                    u.getRecordedBy().getName());
        }
    }

    /**
     * Converts a FundAllocation (with its tranches and utilization) to the DTO;
     * remainingAmount = allocated - utilized.
     */
    public static AllocationDto from(FundAllocation f) {
        var app = f.getDecision().getApplication();
        return new AllocationDto(f.getAllocationId(), app.getApplicationId(), app.getTitle(), app.getStatus(),
                app.getApplicant().getName(), f.getDecision().getDecisionId(), f.getDecision().getApprovedAmount(),
                f.getAllocatedAmount(), f.getAllocatedOn(), f.getSanctionOrderNo(), f.getStatus(), f.getRemarks(),
                f.getPool().getPoolId(), f.getPool().getName(), f.getProcessedBy().getName(),
                f.getReleasedAmount(), f.getUtilizedAmount(), f.getAllocatedAmount().subtract(f.getUtilizedAmount()),
                f.getDisbursements().stream().map(DisbursementDto::from).toList(),
                f.getUtilizations().stream().map(UtilizationDto::from).toList());
    }
}
