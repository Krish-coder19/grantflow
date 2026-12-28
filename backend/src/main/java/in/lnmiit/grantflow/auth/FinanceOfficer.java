/*
 * ======================================================================
 * FILE: FinanceOfficer.java
 * Entity for the FINANCE role (table "finance_officers"). Finance officers manage fund
 * pools, allocate funds, release tranches and record utilization (FundService).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A4 class 5 - FinanceOfficer (G4). Allocates approved funds and releases tranches (UC-011). */
@Entity
@Table(name = "finance_officers")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class FinanceOfficer extends User {

    @Column(length = 30)
    private String officerId;

    @Column(length = 120)
    private String section;

    {
        /** Instance initializer: every new FinanceOfficer gets role FINANCE. */
        setRole(UserRole.FINANCE);
    }
}
