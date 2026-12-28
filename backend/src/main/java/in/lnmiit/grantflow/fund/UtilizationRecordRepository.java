/*
 * ======================================================================
 * FILE: UtilizationRecordRepository.java
 * Spring Data JPA repository for UtilizationRecord.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for UtilizationRecord (A5 Data Access Layer). */
public interface UtilizationRecordRepository extends JpaRepository<UtilizationRecord, String> {

    /** True if this finance user recorded any utilization (blocks role change). */
    boolean existsByRecordedBy_UserId(String userId);
}
