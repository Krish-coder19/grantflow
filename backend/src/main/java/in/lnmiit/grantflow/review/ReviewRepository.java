/*
 * ======================================================================
 * FILE: ReviewRepository.java
 * Spring Data JPA repository for Review.
 * ======================================================================
 */
package in.lnmiit.grantflow.review;

import in.lnmiit.grantflow.common.enums.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** IRepository for Review (A5 Data Access Layer). */
public interface ReviewRepository extends JpaRepository<Review, String> {

    /** Reviews of one application in one status (e.g. SUBMITTED ones shown as feedback). */
    List<Review> findByAssignment_Application_ApplicationIdAndStatus(String applicationId, ReviewStatus status);

    /** All reviews in one status (used by reports). */
    List<Review> findByStatus(ReviewStatus status);
}
