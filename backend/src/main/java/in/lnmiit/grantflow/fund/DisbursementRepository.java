/*
 * ======================================================================
 * FILE: DisbursementRepository.java
 * Spring Data JPA repository for Disbursement.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for Disbursement (A5 Data Access Layer). */
public interface DisbursementRepository extends JpaRepository<Disbursement, String> {

    /** True if this finance user released any tranche (blocks role change). */
    boolean existsByRecordedBy_UserId(String userId);
}
