/*
 * ======================================================================
 * FILE: Milestone.java
 * Entity: a planned project milestone (title, description, target date) for a funded
 * application. The applicant adds them and marks them achieved (FR-034).
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.common.enums.MilestoneStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** ADDED class - Milestone. Key project milestone recorded and tracked against a funded grant (FR-034). */
@Entity
@Table(name = "milestones")
@Getter
@Setter
@NoArgsConstructor
public class Milestone {

    @Id
    @Column(length = 20)
    private String milestoneId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MilestoneStatus status = MilestoneStatus.PENDING;

    private LocalDate achievedOn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    /** Sets the milestone to ACHIEVED with today's date. */
    public void markAchieved() {
        status = MilestoneStatus.ACHIEVED;
        achievedOn = LocalDate.now();
    }
}
