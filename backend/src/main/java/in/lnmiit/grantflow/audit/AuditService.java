/*
 * ======================================================================
 * FILE: AuditService.java
 * Writes and reads the audit trail (NFR-020 accountability). Services call
 * audit.log(action, entityType, entityId, userId, details) after every important action
 * (user changes, submissions, assignments, decisions, allocations, releases, closures).
 * ======================================================================
 */
package in.lnmiit.grantflow.audit;

import in.lnmiit.grantflow.common.id.IdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Writes the audit trail for approvals, rejections, disbursements and other significant actions (NFR-020). */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;
    private final IdGenerator ids;

    /** Saves one audit entry with the current time (id like AUD-000042). */
    @Transactional
    public void log(String action, String entityType, String entityId, String performedBy, String details) {
        AuditLog log = new AuditLog();
        log.setLogId(ids.next("AUD", false, 6));
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setPerformedBy(performedBy);
        log.setTimestamp(LocalDateTime.now());
        log.setDetails(details);
        repository.save(log);
    }

    /** The latest 500 entries, newest first (admin and management only). */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    @Transactional(readOnly = true)
    public List<AuditLog> recent() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "timestamp")).stream().limit(500).toList();
    }
}
