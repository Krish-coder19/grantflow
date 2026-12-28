/*
 * ======================================================================
 * FILE: GrantAdministrator.java
 * Entity for the ADMIN role (table "grant_administrators"). Admins manage users and grant
 * calls, assign reviewers and record decisions (approve / reject / revise).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A4 class 4 - GrantAdministrator (G3). Publishes calls, assigns reviewers, records decisions. */
@Entity
@Table(name = "grant_administrators")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class GrantAdministrator extends User {

    @Column(length = 30)
    private String adminId;

    @Column(length = 120)
    private String office;

    {
        /** Instance initializer: every new GrantAdministrator gets role ADMIN. */
        setRole(UserRole.ADMIN);
    }
}
