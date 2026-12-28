/*
 * ======================================================================
 * FILE: DecisionRepository.java
 * Spring Data JPA repository for Decision.
 * ======================================================================
 */
package in.lnmiit.grantflow.decision;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/** IRepository for Decision (A5 Data Access Layer). */
public interface DecisionRepository extends JpaRepository<Decision, String> {

    /** True if this admin has recorded any decision (blocks role change). */
    boolean existsByDecidedBy_UserId(String userId);

    /** Decision history of an application, oldest first. */
    List<Decision> findByApplication_ApplicationIdOrderByDecidedOnAscDecisionIdAsc(String applicationId);

    /** The latest decision with a given outcome (FundService uses it to get the APPROVED one). */
    Optional<Decision> findFirstByApplication_ApplicationIdAndOutcomeOrderByDecidedOnDescDecisionIdDesc(
            String applicationId, in.lnmiit.grantflow.common.enums.DecisionOutcome outcome);
}
