/*
 * ======================================================================
 * FILE: ApplicantRepository.java
 * Spring Data JPA repository for Applicant. Extending JpaRepository gives
 * save/findById/findAll/delete for free - Spring generates the implementation at runtime.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for Applicant (A5 Data Access Layer). */
public interface ApplicantRepository extends JpaRepository<Applicant, String> {
}
