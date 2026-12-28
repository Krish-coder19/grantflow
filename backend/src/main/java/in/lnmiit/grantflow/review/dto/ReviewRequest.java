/*
 * ======================================================================
 * FILE: ReviewRequest.java
 * DTO: JSON body for saving/submitting a review - list of {criterionId, score, remark},
 * the recommendation and comments. Completeness is checked in Review.submit().
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import in.lnmiit.grantflow.common.enums.Recommendation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Scores per criterion, recommendation and comments (FR-015, FR-016, FR-017). */
public record ReviewRequest(@Valid List<ScoreEntry> scores, Recommendation recommendation,
                            @Size(max = 4000) String comments) {

    /** One criterion score sent from the form. */
    public record ScoreEntry(@NotBlank String criterionId, @NotNull BigDecimal score, @Size(max = 1000) String remark) {
    }
}
