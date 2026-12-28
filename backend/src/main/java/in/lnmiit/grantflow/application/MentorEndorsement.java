/*
 * ======================================================================
 * FILE: MentorEndorsement.java
 * Entity: the faculty mentor's endorsement of an application (endorsed yes/no, comments,
 * date). Created/updated in ApplicationService.endorse(); reset to null if the applicant
 * picks a different mentor.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import in.lnmiit.grantflow.auth.FacultyMentor;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** ADDED class - MentorEndorsement. Holds the faculty mentor's endorsement / comments (FR-013, UC-005, US-005). */
@Entity
@Table(name = "mentor_endorsements")
@Getter
@Setter
@NoArgsConstructor
public class MentorEndorsement {

    @Id
    @Column(length = 20)
    private String endorsementId;

    /** true = endorsed, false = comments only / not endorsed. */
    @Column(nullable = false)
    private Boolean endorsed;

    @Column(length = 2000)
    private String comments;

    private LocalDateTime endorsedOn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id")
    private FacultyMentor mentor;
}
