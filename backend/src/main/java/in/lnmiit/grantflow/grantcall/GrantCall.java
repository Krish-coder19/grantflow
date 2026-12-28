/*
 * ======================================================================
 * FILE: GrantCall.java
 * Entity: a call for proposals (table "grant_calls"), e.g. "Institute Seed Grant 2026-27".
 * Defines the dates, max grant amount, max duration, eligibility and the evaluation
 * criteria reviewers use. Applications can be created/submitted only while isOpen()
 * (status OPEN and today between openDate and closeDate).
 * Note: status is NOT changed automatically after closeDate; isOpen() checks the date.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall;

import in.lnmiit.grantflow.auth.Applicant;
import in.lnmiit.grantflow.common.enums.ApplicantCategory;
import in.lnmiit.grantflow.common.enums.CallStatus;
import in.lnmiit.grantflow.common.enums.EligibilityScope;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A4 class 6 - GrantCall. Call for proposals, e.g. "Institute Seed Grant 2026-27" (FR-006, UC-019).
 * eligibilityCriteria / eligibleApplicants were added because FR-006 requires eligibility criteria
 * and checkEligibility(a) needs data to check against.
 */
@Entity
@Table(name = "grant_calls")
@Getter
@Setter
@NoArgsConstructor
public class GrantCall {

    @Id
    @Column(length = 20)
    private String callId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private LocalDate openDate;

    /** Submission deadline (inclusive). */
    @Column(nullable = false)
    private LocalDate closeDate;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal maxGrantAmount;

    @Column(nullable = false)
    private int maxDurationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CallStatus status = CallStatus.DRAFT;

    @Column(length = 2000)
    private String eligibilityCriteria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EligibilityScope eligibleApplicants = EligibilityScope.ALL;

    /** A1: GrantCall [0..*] ◇ is evaluated by [1..*] EvaluationCriterion (aggregation - criteria are shared). */
    @ManyToMany
    @JoinTable(name = "grant_call_criteria",
            joinColumns = @JoinColumn(name = "call_id"),
            inverseJoinColumns = @JoinColumn(name = "criterion_id"))
    private List<EvaluationCriterion> evaluationCriteria = new ArrayList<>();

    /** + isOpen() : Boolean - status OPEN and today within [openDate, closeDate]. */
    public Boolean isOpen() {
        LocalDate today = LocalDate.now();
        return status == CallStatus.OPEN && !today.isBefore(openDate) && !today.isAfter(closeDate);
    }

    /** True while the submission deadline has not passed (BR-003). */
    public boolean isBeforeDeadline() {
        return !LocalDate.now().isAfter(closeDate);
    }

    /** + checkEligibility(a : Applicant) : Boolean */
    public Boolean checkEligibility(Applicant a) {
        if (a == null || !Boolean.TRUE.equals(a.getIsActive())) return false;
        return switch (eligibleApplicants) {
            case ALL -> true;
            case FACULTY_ONLY -> a.getCategory() == ApplicantCategory.FACULTY;
            case STUDENTS_ONLY -> a.getCategory() == ApplicantCategory.STUDENT;
        };
    }

    /** + open() : void */
    public void open() {
        this.status = CallStatus.OPEN;
    }

    /** + close() : void */
    public void close() {
        this.status = CallStatus.CLOSED;
    }
}
