/*
 * ======================================================================
 * FILE: FinalReportRepository.java
 * Spring Data JPA repository for FinalReport.
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** IRepository for FinalReport (A5 Data Access Layer). */
public interface FinalReportRepository extends JpaRepository<FinalReport, String> {

    /** True if this admin reviewed any final report (blocks role change). */
    boolean existsByReviewedBy_UserId(String userId);

    /** The final report of an application, if submitted. */
    Optional<FinalReport> findByApplication_ApplicationId(String applicationId);
}
