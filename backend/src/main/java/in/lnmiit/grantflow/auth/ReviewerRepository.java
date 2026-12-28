/*
 * ======================================================================
 * FILE: ReviewerRepository.java
 * Spring Data JPA repository for Reviewer (used by ReviewService.assign()).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for Reviewer (A5 Data Access Layer). */
public interface ReviewerRepository extends JpaRepository<Reviewer, String> {
}
