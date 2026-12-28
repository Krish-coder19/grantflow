/*
 * ======================================================================
 * FILE: DecisionRequest.java
 * DTO: JSON body of POST /api/applications/{id}/decision - outcome, approvedAmount
 * (needed for APPROVED) and remarks (needed for REJECTED / REVISE).
 * ======================================================================
 */
package in.lnmiit.grantflow.decision.dto;

import in.lnmiit.grantflow.common.enums.DecisionOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** FR-020/021/022 - approve (with amount), reject (with reason) or request revision (with comments). */
public record DecisionRequest(@NotNull DecisionOutcome outcome, BigDecimal approvedAmount,
                              @Size(max = 2000) String remarks) {
}
