/*
 * ======================================================================
 * FILE: FinanceOfficerRepository.java
 * Spring Data JPA repository for FinanceOfficer (FundService uses it to record who processed an allocation).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for FinanceOfficer (A5 Data Access Layer). */
public interface FinanceOfficerRepository extends JpaRepository<FinanceOfficer, String> {
}
