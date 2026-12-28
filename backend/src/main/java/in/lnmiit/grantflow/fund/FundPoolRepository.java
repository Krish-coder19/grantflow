/*
 * ======================================================================
 * FILE: FundPoolRepository.java
 * Spring Data JPA repository for FundPool.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** IRepository for FundPool (A5 Data Access Layer). */
public interface FundPoolRepository extends JpaRepository<FundPool, String> {

    /** All pools, latest fiscal year first. */
    List<FundPool> findAllByOrderByFiscalYearDescNameAsc();
}
