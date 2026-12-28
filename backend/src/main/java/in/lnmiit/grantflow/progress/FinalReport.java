/*
 * ======================================================================
 * FILE: FinalReport.java
 * Entity: the final report of a funded project (summary, outcomes, optional uploaded
 * document). One per application. SUBMITTED -> admin sets ACCEPTED or REVISION_REQUIRED.
 * Only an ACCEPTED final report allows the grant to be closed (BR-011).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.auth.GrantAdministrator;
import in.lnmiit.grantflow.common.enums.FinalReportStatus;
import in.lnmiit.grantflow.document.Document;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** ADDED class - FinalReport. Final project report submitted before closure (FR-035, FR-036, BR-011). */
@Entity
@Table(name = "final_reports")
@Getter
@Setter
@NoArgsConstructor
public class FinalReport {

    @Id
    @Column(length = 20)
    private String reportId;

    @Column(nullable = false, length = 4000)
    private String summary;

    @Column(length = 4000)
    private String outcomes;

    @Column(nullable = false)
    private LocalDate submittedOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private FinalReportStatus status = FinalReportStatus.SUBMITTED;

    @Column(length = 2000)
    private String reviewRemarks;

    private LocalDate reviewedOn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private GrantAdministrator reviewedBy;

    /** Optional uploaded report file (a Document of type FINAL_REPORT). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private Document document;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", unique = true)
    private Application application;
}
