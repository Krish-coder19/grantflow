/*
 * ======================================================================
 * FILE: AwaitingAllocationDto.java
 * DTO: one row of the finance "Allocate Funds" list - an approved application with its
 * approved amount and, if one exists, the id of its PENDING allocation.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** UC-011 step 1: approved applications awaiting fund allocation. */
public record AwaitingAllocationDto(String applicationId, String title, String applicantName, String callTitle,
                                    String decisionId, BigDecimal approvedAmount, LocalDate decidedOn,
                                    String pendingAllocationId) {
}
