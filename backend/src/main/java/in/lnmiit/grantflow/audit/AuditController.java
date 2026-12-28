/*
 * ======================================================================
 * FILE: AuditController.java
 * REST endpoint for the audit log screen (admin and management only).
 * ======================================================================
 */
package in.lnmiit.grantflow.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** HTTP layer for the audit trail. */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    /** GET /api/audit - the latest 500 audit entries, newest first. */
    @GetMapping
    public List<AuditLog> recent() {
        return auditService.recent();
    }
}
