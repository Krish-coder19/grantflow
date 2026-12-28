/*
 * ======================================================================
 * FILE: CoInvestigator.java
 * Entity: a team member listed on an application (name, e-mail, institution, role).
 * Aggregation with Application: the application_id link is cleared when the team list is
 * edited, but the rows are not deleted (no cascade delete).
 * EMAIL is a simple regular expression used by validateEmail() before submission.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.regex.Pattern;

/**
 * A4 class 8 - CoInvestigator. Team member working with the applicant.
 * A2: Application [1] ◇ includes [0..*] CoInvestigator (aggregation - records outlive the application).
 */
@Entity
@Table(name = "co_investigators")
@Getter
@Setter
@NoArgsConstructor
public class CoInvestigator {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Id
    @Column(length = 20)
    private String coInvId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(length = 160)
    private String institution;

    @Column(length = 120)
    private String roleInProject;

    /** + updateDetails() : void */
    public void updateDetails(String name, String email, String institution, String roleInProject) {
        this.name = name;
        this.email = email;
        this.institution = institution;
        this.roleInProject = roleInProject;
    }

    /** + validateEmail() : Boolean */
    public Boolean validateEmail() {
        return email != null && EMAIL.matcher(email).matches();
    }
}
