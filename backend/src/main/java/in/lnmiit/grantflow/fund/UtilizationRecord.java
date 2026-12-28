/*
 * ======================================================================
 * FILE: UtilizationRecord.java
 * Entity: one spending entry recorded by finance against an allocation (amount,
 * description, date). FR-028/029: the total of these may not exceed the allocated amount.
 * ======================================================================
 */
package in.lnmiit.grantflow.fund;

import in.lnmiit.grantflow.auth.FinanceOfficer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** ADDED class - UtilizationRecord (A2 §16). Spending recorded against an allocation (FR-028, FR-029, BR-008). */
@Entity
@Table(name = "utilization_records")
@Getter
@Setter
@NoArgsConstructor
public class UtilizationRecord {

    @Id
    @Column(length = 20)
    private String recordId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amountUtilized;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false)
    private LocalDate date;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by")
    private FinanceOfficer recordedBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "allocation_id")
    private FundAllocation allocation;
}
