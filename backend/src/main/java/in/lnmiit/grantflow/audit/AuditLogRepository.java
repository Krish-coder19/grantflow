/*
 * ======================================================================
 * FILE: AuditLogRepository.java
 * Spring Data JPA repository for AuditLog.
 * ======================================================================
 */
package in.lnmiit.grantflow.audit;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for AuditLog (A5 Data Access Layer). */
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {
}
