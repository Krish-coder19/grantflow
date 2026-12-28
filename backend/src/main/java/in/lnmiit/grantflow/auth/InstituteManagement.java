/*
 * ======================================================================
 * FILE: InstituteManagement.java
 * Entity for the MANAGEMENT role (table "institute_management"), e.g. the Dean.
 * Read-only role: sees all applications, reports and dashboards (FR-046) but cannot decide.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ADDED class - InstituteManagement. A2 user class 11.6; needed for FR-046 and US-014
 * (aggregated reports and dashboards).
 */
@Entity
@Table(name = "institute_management")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class InstituteManagement extends User {

    @Column(length = 30)
    private String managementId;

    @Column(length = 80)
    private String designation;

    {
        /** Instance initializer: every new InstituteManagement user gets role MANAGEMENT. */
        setRole(UserRole.MANAGEMENT);
    }
}
