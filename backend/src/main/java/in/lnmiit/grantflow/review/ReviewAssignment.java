/*
 * ======================================================================
 * FILE: ReviewAssignment.java
 * Entity: "reviewer X must review application Y by date Z" (table "review_assignments").
 * Implements State Diagram 02 with methods: accept(), decline(), declareConflict(),
 * markCompleted(), cancelBecauseWithdrawn(). Each method first checks the current
 * status (require) and throws 409 for an illegal move.
 * round = which review round of the application this belongs to (a resubmitted
 * application starts round 2, 3, ...). The Review is linked one-to-one.
 * ======================================================================
 */
package in.lnmiit.grantflow.review;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.auth.GrantAdministrator;
import in.lnmiit.grantflow.auth.Reviewer;
import in.lnmiit.grantflow.common.enums.AssignmentStatus;
import in.lnmiit.grantflow.common.error.BusinessException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A4 class 12 - ReviewAssignment. Links one application to one reviewer; tracks acceptance / conflict.
 * Transitions follow A5 State Diagram 02.
 */
@Entity
@Table(name = "review_assignments")
@Getter
@Setter
@NoArgsConstructor
public class ReviewAssignment {

    @Id
    @Column(length = 20)
    private String assignmentId;

    @Column(nullable = false)
    private LocalDate assignedOn;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssignmentStatus status = AssignmentStatus.PENDING;

    @Column(nullable = false)
    private Boolean conflictDeclared = false;

    @Column(length = 1000)
    private String declineReason;

    /** Which review round of the application this assignment belongs to. */
    @Column(nullable = false)
    private int round = 1;

    /** S3: Application [1] is reviewed through [0..*] ReviewAssignment. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    /** S4: Reviewer [1] holds [0..*] ReviewAssignment. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private Reviewer reviewer;

    /** S5: GrantAdministrator [1] creates [0..*] ReviewAssignment. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by")
    private GrantAdministrator assignedBy;

    /** S6: ReviewAssignment [1] yields [0..1] Review. */
    @OneToOne(mappedBy = "assignment", fetch = FetchType.LAZY)
    private Review review;

    /** + accept() : void - PENDING -> ACCEPTED (capacity guard checked by ReviewService). */
    public void accept() {
        require(AssignmentStatus.PENDING, "accept");
        status = AssignmentStatus.ACCEPTED;
    }

    /** + decline(reason : String) : void - PENDING -> DECLINED, conflictDeclared = true. */
    public void decline(String reason) {
        require(AssignmentStatus.PENDING, "decline");
        status = AssignmentStatus.DECLINED;
        conflictDeclared = true;
        declineReason = reason;
    }

    /** Reviewer.declareConflict(a) on an accepted assignment: ACCEPTED -> DECLINED. */
    public void declareConflict(String reason) {
        require(AssignmentStatus.ACCEPTED, "declare a conflict on");
        status = AssignmentStatus.DECLINED;
        conflictDeclared = true;
        declineReason = reason;
    }

    /** + markCompleted() : void - ACCEPTED -> COMPLETED. */
    public void markCompleted() {
        require(AssignmentStatus.ACCEPTED, "complete");
        status = AssignmentStatus.COMPLETED;
    }

    /** The application was withdrawn while this assignment was still open. */
    public void cancelBecauseWithdrawn() {
        if (status == AssignmentStatus.PENDING || status == AssignmentStatus.ACCEPTED) {
            status = AssignmentStatus.DECLINED;
            declineReason = "Application withdrawn by the applicant.";
        }
    }

    /** + isOverdue() : Boolean - due date passed and review not submitted. */
    public Boolean isOverdue() {
        return (status == AssignmentStatus.PENDING || status == AssignmentStatus.ACCEPTED)
                && LocalDate.now().isAfter(dueDate);
    }

    /** Guard used by the transition methods: throws 409 unless the status is the expected one. */
    private void require(AssignmentStatus expected, String action) {
        if (status != expected) {
            throw BusinessException.conflict("Cannot " + action + " an assignment that is " + status + ".");
        }
    }
}
