/*
 * ======================================================================
 * FILE: AuditLog.java
 * Entity: one audit-trail entry (table "audit_logs"): what happened (action, e.g.
 * DECISION_APPROVED), on which object, by whom, when and details. Entries are only ever
 * added, never edited, so there is a permanent record of approvals and money actions.
 * ======================================================================
 */
package in.lnmiit.grantflow.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** ADDED class - AuditLog. Records significant administrative and financial actions (FR-025, NFR-007, NFR-020). */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @Column(length = 20)
    private String logId;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(nullable = false, length = 40)
    private String entityType;

    @Column(nullable = false, length = 40)
    private String entityId;

    /** userId of the actor. */
    @Column(nullable = false, length = 20)
    private String performedBy;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(length = 1000)
    private String details;
}
