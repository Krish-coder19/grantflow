/*
 * ======================================================================
 * FILE: CriterionDto.java
 * DTO: an evaluation criterion as sent to the UI.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall.dto;

import in.lnmiit.grantflow.grantcall.EvaluationCriterion;

import java.math.BigDecimal;

/** Criterion data for screens. */
public record CriterionDto(String criterionId, String name, String description, int maxScore, BigDecimal weightage) {

    /** Converts an EvaluationCriterion entity to the DTO. */
    public static CriterionDto from(EvaluationCriterion c) {
        return new CriterionDto(c.getCriterionId(), c.getName(), c.getDescription(), c.getMaxScore(), c.getWeightage());
    }
}
