/*
 * ======================================================================
 * FILE: ConsolidatedReviewDto.java
 * DTO: the admin's consolidated review summary for one application (FR-018).
 * allReviewsComplete = at least one completed and none still pending.
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import in.lnmiit.grantflow.common.enums.Recommendation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** FR-018 consolidated reviewer recommendations for an application. */
public record ConsolidatedReviewDto(String applicationId, int currentRound, int completed, int pending, int declined,
                                    boolean allReviewsComplete, BigDecimal averageScore,
                                    Map<Recommendation, Long> recommendations, List<Entry> entries) {

    /** One assignment together with its submitted review (null if not submitted). */
    public record Entry(AssignmentDto assignment, ReviewDto review) {
    }
}
