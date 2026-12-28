/*
 * ======================================================================
 * FILE: GrantCallRepository.java
 * Spring Data JPA repository for GrantCall.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall;

import in.lnmiit.grantflow.common.enums.CallStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/** IRepository for GrantCall (A5 Data Access Layer). */
public interface GrantCallRepository extends JpaRepository<GrantCall, String> {

    /** All calls, newest first (admin list). */
    List<GrantCall> findAllByOrderByOpenDateDesc();

    /** Calls in the given statuses, nearest deadline first (applicant list). */
    List<GrantCall> findByStatusInOrderByCloseDateAsc(Collection<CallStatus> statuses);

    /** Calls in one status (ReminderService uses OPEN). */
    List<GrantCall> findByStatus(CallStatus status);
}
