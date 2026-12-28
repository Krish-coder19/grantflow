/*
 * ======================================================================
 * FILE: CoInvestigatorRepository.java
 * Spring Data JPA repository for CoInvestigator.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for CoInvestigator (A5 Data Access Layer). */
public interface CoInvestigatorRepository extends JpaRepository<CoInvestigator, String> {
}
