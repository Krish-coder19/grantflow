/*
 * ======================================================================
 * FILE: ApplicationRepository.java
 * Spring Data JPA repository for Application. Most queries are derived from the method
 * name (findByApplicant_UserId... = WHERE applicant.userId = ?). search() is a custom
 * JPQL query used by the admin/management list with optional status and call filters.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import org.springframework.data.jpa.repository.JpaRepository;
import in.lnmiit.grantflow.common.enums.AppStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/** IRepository for Application (A5 Data Access Layer). */
public interface ApplicationRepository extends JpaRepository<Application, String> {

    /** True if this applicant has any application (blocks role change). */
    boolean existsByApplicant_UserId(String userId);

    /** True if this mentor is listed on any application. */
    boolean existsByMentor_UserId(String userId);

    /** An applicant's own applications, newest first. */
    List<Application> findByApplicant_UserIdOrderBySubmissionDateDesc(String applicantId);

    /** Applications a mentor is listed on, excluding one status (drafts). */
    List<Application> findByMentor_UserIdAndStatusNotOrderBySubmissionDateDesc(String mentorId, AppStatus excluded);

    /** Applications in any of the given statuses (finance list). */
    List<Application> findByStatusInOrderBySubmissionDateDesc(Collection<AppStatus> statuses);

    /** Applications of one call in one status (deadline reminders for drafts). */
    List<Application> findByGrantCall_CallIdAndStatus(String callId, AppStatus status);

    /** All applications in one status (e.g. APPROVED ones awaiting fund allocation). */
    List<Application> findByStatus(AppStatus status);

    /**
     * Admin/management search: all non-draft applications, optionally filtered by status
     * and call; a null parameter means "no filter".
     */
    @Query("select a from Application a where a.status <> in.lnmiit.grantflow.common.enums.AppStatus.DRAFT "
            + "and (:status is null or a.status = :status) and (:callId is null or a.grantCall.callId = :callId) "
            + "order by a.submissionDate desc")
    List<Application> search(@Param("status") AppStatus status, @Param("callId") String callId);
}
