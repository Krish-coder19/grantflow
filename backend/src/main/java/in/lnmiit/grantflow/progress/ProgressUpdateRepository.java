/*
 * ======================================================================
 * FILE: ProgressUpdateRepository.java
 * Spring Data JPA repository for ProgressUpdate.
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** IRepository for ProgressUpdate (A5 Data Access Layer). */
public interface ProgressUpdateRepository extends JpaRepository<ProgressUpdate, String> {

    /** True if this user commented on any progress update (blocks role change). */
    boolean existsByReviewedBy_UserId(String userId);

    /** Progress history of a project, newest first. */
    List<ProgressUpdate> findByApplication_ApplicationIdOrderBySubmissionDateDescUpdateIdDesc(String applicationId);
}
