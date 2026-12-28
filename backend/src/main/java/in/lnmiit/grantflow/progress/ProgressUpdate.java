/*
 * ======================================================================
 * FILE: ProgressUpdate.java
 * Entity: one progress update written by the applicant of a funded project, optionally
 * about a milestone; an admin or reviewer can add comments (FR-032, FR-033). The list
 * of updates is the project's progress history (FR-037).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.auth.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** ADDED class - ProgressUpdate (A2 §16). Periodic progress update for a funded project (FR-032, FR-033, FR-037). */
@Entity
@Table(name = "progress_updates")
@Getter
@Setter
@NoArgsConstructor
public class ProgressUpdate {

    @Id
    @Column(length = 20)
    private String updateId;

    /** Optional milestone this update reports on. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "milestone_id")
    private Milestone milestone;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false)
    private LocalDate submissionDate;

    @Column(length = 2000)
    private String reviewerComments;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    private LocalDate reviewedOn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;
}
