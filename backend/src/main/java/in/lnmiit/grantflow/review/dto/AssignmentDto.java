/*
 * ======================================================================
 * FILE: AssignmentDto.java
 * DTO: one review assignment as shown in the reviewer's list and the admin panel
 * (application info, reviewer, dates, status, overdue flag and the review's score).
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.AssignmentStatus;
import in.lnmiit.grantflow.common.enums.Recommendation;
import in.lnmiit.grantflow.common.enums.ReviewStatus;
import in.lnmiit.grantflow.review.Review;
import in.lnmiit.grantflow.review.ReviewAssignment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Assignment data for screens. */
public record AssignmentDto(String assignmentId, String applicationId, String applicationTitle, AppStatus applicationStatus,
                            String callTitle, String reviewerId, String reviewerName, String assignedBy,
                            LocalDate assignedOn, LocalDate dueDate, AssignmentStatus status, Boolean conflictDeclared,
                            String declineReason, int round, Boolean overdue,
                            ReviewStatus reviewStatus, BigDecimal overallScore, Recommendation recommendation) {

    /** Converts a ReviewAssignment (and its Review, if any) to the DTO. */
    public static AssignmentDto from(ReviewAssignment ra) {
        Review r = ra.getReview();
        return new AssignmentDto(ra.getAssignmentId(), ra.getApplication().getApplicationId(),
                ra.getApplication().getTitle(), ra.getApplication().getStatus(),
                ra.getApplication().getGrantCall().getTitle(), ra.getReviewer().getUserId(), ra.getReviewer().getName(),
                ra.getAssignedBy().getName(), ra.getAssignedOn(), ra.getDueDate(), ra.getStatus(),
                ra.getConflictDeclared(), ra.getDeclineReason(), ra.getRound(), ra.isOverdue(),
                r == null ? null : r.getStatus(), r == null ? null : r.getOverallScore(),
                r == null ? null : r.getRecommendation());
    }
}
