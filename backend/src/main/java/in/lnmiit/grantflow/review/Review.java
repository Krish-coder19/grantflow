/*
 * ======================================================================
 * FILE: Review.java
 * Entity: a reviewer's evaluation of an application (table "reviews"): one CriterionScore
 * per evaluation criterion, overall score, recommendation and comments.
 * DRAFT while being filled in (saveDraft), SUBMITTED once sent (submit) - after that it
 * can no longer be changed (ensureDraft).
 * OVERALL SCORE (percent) = sum of (score/maxScore x weightage) / sum of weightages x 100.
 * Example: 8/10 x 40 + 7/10 x 30 + 9/10 x 30 = 32 + 21 + 27 = 80 out of 100 -> 80.00.
 * To change how the score is calculated, edit computeOverallScore()
 * (and EvaluationCriterion.getWeightedScore()).
 * ======================================================================
 */
package in.lnmiit.grantflow.review;

import in.lnmiit.grantflow.common.enums.Recommendation;
import in.lnmiit.grantflow.common.enums.ReviewStatus;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.grantcall.EvaluationCriterion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** A4 class 13 - Review. Reviewer's scored evaluation with recommendation and comments. */
@Entity
@Table(name = "reviews")
@Getter
@Setter
@NoArgsConstructor
public class Review {

    @Id
    @Column(length = 20)
    private String reviewId;

    /** Weighted score in percent (0-100). */
    @Column(precision = 6, scale = 2)
    private BigDecimal overallScore;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Recommendation recommendation;

    @Column(length = 4000)
    private String comments;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewStatus status = ReviewStatus.DRAFT;

    private LocalDate submittedOn;

    /** S6: yielded by exactly one ReviewAssignment. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", unique = true)
    private ReviewAssignment assignment;

    /** C4: Review [1] ◆ consists of [1..*] CriterionScore. */
    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CriterionScore> scores = new ArrayList<>();

    /** + addScore(c : EvaluationCriterion, v : Decimal) : void - adds or replaces the score for c. */
    public void addScore(EvaluationCriterion c, BigDecimal v, String remark, String newScoreId) {
        ensureDraft();
        if (!c.isValidScore(v)) {
            throw BusinessException.badRequest("Score for \"" + c.getName() + "\" must be between 0 and " + c.getMaxScore() + ".");
        }
        CriterionScore cs = scores.stream()
                .filter(s -> s.getCriterion().getCriterionId().equals(c.getCriterionId()))
                .findFirst()
                .orElseGet(() -> {
                    CriterionScore n = new CriterionScore();
                    n.setScoreId(newScoreId);
                    n.setCriterion(c);
                    n.setReview(this);
                    scores.add(n);
                    return n;
                });
        cs.setScore(v);
        cs.setRemark(remark);
    }

    /** + computeOverallScore() : Decimal - Σ weighted scores / Σ weightage x 100. */
    public BigDecimal computeOverallScore() {
        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal weights = BigDecimal.ZERO;
        for (CriterionScore s : scores) {
            weighted = weighted.add(s.getWeightedScore());
            weights = weights.add(s.getCriterion().getWeightage());
        }
        overallScore = weights.signum() == 0 ? BigDecimal.ZERO
                : weighted.divide(weights, 6, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
        return overallScore;
    }

    /** + saveDraft() : void - incomplete evaluation stays a draft and is not counted (UC-007 alt flow). */
    public void saveDraft() {
        ensureDraft();
        computeOverallScore();
    }

    /** + submit() : void - all required fields must be complete (UC-007 step 6). */
    public void submit(List<EvaluationCriterion> requiredCriteria) {
        ensureDraft();
        List<String> missing = new ArrayList<>();
        for (EvaluationCriterion c : requiredCriteria) {
            boolean scored = scores.stream().anyMatch(s -> s.getCriterion().getCriterionId().equals(c.getCriterionId()));
            if (!scored) missing.add("Score for \"" + c.getName() + "\" is missing.");
        }
        if (recommendation == null) missing.add("Select a recommendation.");
        if (comments == null || comments.isBlank()) missing.add("Comments / justification are required.");
        if (!missing.isEmpty()) {
            throw BusinessException.badRequest("Complete all required review fields before submission.", missing);
        }
        computeOverallScore();
        status = ReviewStatus.SUBMITTED;
        submittedOn = LocalDate.now();
    }

    /** Throws 409 if the review was already submitted (a submitted review is read-only). */
    private void ensureDraft() {
        if (status != ReviewStatus.DRAFT) {
            throw BusinessException.conflict("This review has already been submitted.");
        }
    }
}
