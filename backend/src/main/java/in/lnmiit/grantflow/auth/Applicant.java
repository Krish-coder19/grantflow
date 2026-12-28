/*
 * ======================================================================
 * FILE: Applicant.java
 * Entity for the APPLICANT role (table "applicants", joined to "users" by user_id).
 * Adds applicant-only fields: employeeId (faculty), rollNo (students), category,
 * department, designation, researchArea. Applicants create and submit applications.
 * category is used by GrantCall.checkEligibility().
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.ApplicantCategory;
import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A4 class 2 - Applicant (G1). Faculty member / PI, student or researcher who applies for a seed grant (UC-004).
 * employeeId is optional and rollNo/category were added because A1/A2 also allow students and researchers.
 */
@Entity
@Table(name = "applicants")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class Applicant extends User {

    @Column(length = 30)
    private String employeeId;

    @Column(length = 30)
    private String rollNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicantCategory category = ApplicantCategory.FACULTY;

    @Column(length = 120)
    private String department;

    @Column(length = 80)
    private String designation;

    @Column(length = 120)
    private String researchArea;

    {
        /** Instance initializer: every new Applicant object automatically gets role APPLICANT. */
        setRole(UserRole.APPLICANT);
    }
}
