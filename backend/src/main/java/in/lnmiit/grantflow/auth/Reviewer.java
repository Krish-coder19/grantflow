/*
 * ======================================================================
 * FILE: Reviewer.java
 * Entity for the REVIEWER role (table "reviewers"). Reviewers accept/decline assignments
 * and score applications. expertiseAreas is stored in a separate table
 * "reviewer_expertise" (@ElementCollection). maxActiveReviews limits how many
 * PENDING/ACCEPTED assignments a reviewer may hold (checked in ReviewService.assign/accept).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** A4 class 3 - Reviewer (G2). Subject expert who evaluates assigned applications (UC-007). */
@Entity
@Table(name = "reviewers")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class Reviewer extends User {

    /** expertiseAreas : String[1..*] */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reviewer_expertise", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "expertise_area", length = 120)
    private List<String> expertiseAreas = new ArrayList<>();

    @Column(length = 160)
    private String institution;

    @Column(nullable = false)
    private int maxActiveReviews = 5;

    {
        /** Instance initializer: every new Reviewer gets role REVIEWER. */
        setRole(UserRole.REVIEWER);
    }
}
