/*
 * ======================================================================
 * FILE: EvaluationCriterion.java
 * Entity: one rubric criterion used to score applications (e.g. "Scientific merit",
 * max score 10, weightage 40). Criteria are shared between calls (many-to-many).
 * Weighted score of one criterion = (score / maxScore) x weightage;
 * Review.computeOverallScore() adds these up.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A4 class 14 - EvaluationCriterion. Rubric criterion with maximum score and weightage; reusable across calls (A1). */
@Entity
@Table(name = "evaluation_criteria")
@Getter
@Setter
@NoArgsConstructor
public class EvaluationCriterion {

    @Id
    @Column(length = 20)
    private String criterionId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private int maxScore;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightage;

    /** + isValidScore(v) : Boolean - score must lie within 0..maxScore. */
    public Boolean isValidScore(BigDecimal v) {
        return v != null && v.signum() >= 0 && v.compareTo(BigDecimal.valueOf(maxScore)) <= 0;
    }

    /** + getWeightedScore(v) : Decimal - (v / maxScore) x weightage. */
    public BigDecimal getWeightedScore(BigDecimal v) {
        if (v == null || maxScore == 0) return BigDecimal.ZERO;
        return v.divide(BigDecimal.valueOf(maxScore), 6, RoundingMode.HALF_UP).multiply(weightage);
    }
}
