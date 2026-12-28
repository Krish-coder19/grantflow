/*
 * ======================================================================
 * FILE: EvaluationCriterionRepository.java
 * Spring Data JPA repository for EvaluationCriterion.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for EvaluationCriterion (A5 Data Access Layer). */
public interface EvaluationCriterionRepository extends JpaRepository<EvaluationCriterion, String> {
}
