/*
 * ======================================================================
 * FILE: FundAllocationRepository.java
 * Spring Data JPA repository for FundAllocation.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** IRepository for FundAllocation (A5 Data Access Layer). */
public interface FundAllocationRepository extends JpaRepository<FundAllocation, String> {

    /** True if this finance user processed any allocation (blocks role change). */
    boolean existsByProcessedBy_UserId(String userId);

    /** The allocation of an application, if any. */
    Optional<FundAllocation> findByDecision_Application_ApplicationId(String applicationId);

    /** The allocation created for a decision, if any (one decision -> at most one allocation). */
    Optional<FundAllocation> findByDecision_DecisionId(String decisionId);

    /** All allocations, newest first. */
    List<FundAllocation> findAllByOrderByAllocatedOnDesc();
}
