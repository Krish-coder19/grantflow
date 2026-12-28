/*
 * ======================================================================
 * FILE: GrantCallDto.java
 * DTO: a grant call as sent to the UI, including isOpen (computed) and its criteria.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall.dto;

import in.lnmiit.grantflow.common.enums.CallStatus;
import in.lnmiit.grantflow.common.enums.EligibilityScope;
import in.lnmiit.grantflow.grantcall.GrantCall;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Grant call data for screens. */
public record GrantCallDto(String callId, String title, String description, LocalDate openDate, LocalDate closeDate,
                           BigDecimal maxGrantAmount, int maxDurationMonths, CallStatus status,
                           String eligibilityCriteria, EligibilityScope eligibleApplicants,
                           Boolean isOpen, List<CriterionDto> evaluationCriteria) {

    /** Converts a GrantCall entity to the DTO. */
    public static GrantCallDto from(GrantCall c) {
        return new GrantCallDto(c.getCallId(), c.getTitle(), c.getDescription(), c.getOpenDate(), c.getCloseDate(),
                c.getMaxGrantAmount(), c.getMaxDurationMonths(), c.getStatus(), c.getEligibilityCriteria(),
                c.getEligibleApplicants(), c.isOpen(),
                c.getEvaluationCriteria().stream().map(CriterionDto::from).toList());
    }
}
