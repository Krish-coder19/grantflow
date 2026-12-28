/*
 * ======================================================================
 * FILE: FacultyMentor.java
 * Entity for the MENTOR role (table "faculty_mentors"). A faculty member that an
 * applicant (usually a student) lists as mentor; the mentor can endorse or comment on
 * the application (FR-013, ApplicationService.endorse()).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ADDED class - FacultyMentor. A2 user class 11.2; needed for FR-013 / UC-005 (mentor endorsement),
 * which A4 left out as a Could-Have.
 */
@Entity
@Table(name = "faculty_mentors")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class FacultyMentor extends User {

    @Column(length = 30)
    private String facultyId;

    @Column(length = 120)
    private String department;

    @Column(length = 80)
    private String designation;

    {
        /** Instance initializer: every new FacultyMentor gets role MENTOR. */
        setRole(UserRole.MENTOR);
    }
}
