/*
 * ======================================================================
 * FILE: ReviewAssignmentRepository.java
 * Spring Data JPA repository for ReviewAssignment. Queries are derived from method names
 * (e.g. countByReviewer_UserIdAndStatusIn counts a reviewer's active assignments).
 * ======================================================================
 */
package in.lnmiit.grantflow.review;

import org.springframework.data.jpa.repository.JpaRepository;
import in.lnmiit.grantflow.common.enums.AssignmentStatus;

import java.util.Collection;
import java.util.List;

/** IRepository for ReviewAssignment (A5 Data Access Layer). */
public interface ReviewAssignmentRepository extends JpaRepository<ReviewAssignment, String> {

    /** True if the user was ever assigned as reviewer (blocks role change). */
    boolean existsByReviewer_UserId(String userId);

    /** True if this admin ever assigned a reviewer. */
    boolean existsByAssignedBy_UserId(String userId);

    /** True if this reviewer has any assignment for this application. */
    boolean existsByApplication_ApplicationIdAndReviewer_UserId(String applicationId, String reviewerId);

    /** Reviewer still involved with the application (a declined / conflicted reviewer loses access). */
    boolean existsByApplication_ApplicationIdAndReviewer_UserIdAndStatusNot(String applicationId, String reviewerId,
                                                                            AssignmentStatus excluded);

    /** All assignments of an application, ordered by round then date (admin view). */
    List<ReviewAssignment> findByApplication_ApplicationIdOrderByRoundAscAssignedOnAsc(String applicationId);

    /** Assignments of one application in one review round. */
    List<ReviewAssignment> findByApplication_ApplicationIdAndRound(String applicationId, int round);

    /** A reviewer's assignments, nearest due date first. */
    List<ReviewAssignment> findByReviewer_UserIdOrderByDueDateAsc(String reviewerId);

    /** How many assignments of a reviewer are in the given statuses (workload limit). */
    long countByReviewer_UserIdAndStatusIn(String reviewerId, Collection<AssignmentStatus> statuses);

    /** All assignments in the given statuses (ReminderService: open reviews). */
    List<ReviewAssignment> findByStatusIn(Collection<AssignmentStatus> statuses);
}
