/*
 * ======================================================================
 * FILE: ReviewDto.java
 * DTO: a review with all its criterion scores, as shown on the review form and the admin panel.
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import in.lnmiit.grantflow.common.enums.Recommendation;
import in.lnmiit.grantflow.common.enums.ReviewStatus;
import in.lnmiit.grantflow.review.Review;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Review data for screens. */
public record ReviewDto(String reviewId, ReviewStatus status, BigDecimal overallScore, Recommendation recommendation,
                        String comments, LocalDate submittedOn, List<ScoreDto> scores) {

    /** One criterion's score with the criterion's name, max score and weightage. */
    public record ScoreDto(String criterionId, String criterionName, int maxScore, BigDecimal weightage,
                           BigDecimal score, String remark) {
    }

    /** Converts a Review entity to the DTO (null if there is no review yet). */
    public static ReviewDto from(Review r) {
        if (r == null) return null;
        return new ReviewDto(r.getReviewId(), r.getStatus(), r.getOverallScore(), r.getRecommendation(), r.getComments(),
                r.getSubmittedOn(), r.getScores().stream().map(s -> new ScoreDto(s.getCriterion().getCriterionId(),
                        s.getCriterion().getName(), s.getCriterion().getMaxScore(), s.getCriterion().getWeightage(),
                        s.getScore(), s.getRemark())).toList());
    }
}
