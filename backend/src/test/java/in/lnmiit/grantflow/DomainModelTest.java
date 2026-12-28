/*
 * ======================================================================
 * FILE: DomainModelTest.java
 * TEST: plain unit tests of the entity methods (no Spring, no database) - budget totals,
 * grant call open/eligibility, the Application and ReviewAssignment state machines,
 * document format rules, review scoring and fund pool balance.
 * ======================================================================
 */
package in.lnmiit.grantflow;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.Budget;
import in.lnmiit.grantflow.application.BudgetItem;
import in.lnmiit.grantflow.auth.Applicant;
import in.lnmiit.grantflow.common.enums.*;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.document.Document;
import in.lnmiit.grantflow.fund.FundPool;
import in.lnmiit.grantflow.grantcall.EvaluationCriterion;
import in.lnmiit.grantflow.grantcall.GrantCall;
import in.lnmiit.grantflow.review.Review;
import in.lnmiit.grantflow.review.ReviewAssignment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit tests of the A4 class operations - no Spring, no database. */
class DomainModelTest {

    /** Test helper: an open call valid from yesterday to next month (max Rs. 5,00,000, 12 months). */
    static GrantCall call() {
        GrantCall c = new GrantCall();
        c.setOpenDate(LocalDate.now().minusDays(1));
        c.setCloseDate(LocalDate.now().plusDays(1));
        c.setMaxGrantAmount(new BigDecimal("500000"));
        c.setMaxDurationMonths(12);
        c.setStatus(CallStatus.OPEN);
        return c;
    }

    /** Test helper: a budget item with the given amount. */
    static BudgetItem item(String amount) {
        BudgetItem i = new BudgetItem();
        i.setCategory(BudgetCategory.EQUIPMENT);
        i.setDescription("x");
        i.setAmount(new BigDecimal(amount));
        return i;
    }

    /** Budget total 250000 + 120000 + 50000 = 420000 and it is within the 500000 cap. */
    @Test
    @DisplayName("Budget.calculateTotal / validateAgainstCap (A4 §2.4: 250000+120000+50000 = 420000 ≤ 500000)")
    void budget() {
        Budget b = new Budget();
        b.addItem(item("250000"));
        b.addItem(item("120000"));
        b.addItem(item("50000"));
        assertThat(b.calculateTotal()).isEqualByComparingTo("420000");
        assertThat(b.validateAgainstCap(new BigDecimal("500000"))).isTrue();
        b.addItem(item("100000"));
        assertThat(b.validateAgainstCap(new BigDecimal("500000"))).isFalse();
    }

    /** isOpen() depends on status and dates; checkEligibility() depends on category. */
    @Test
    @DisplayName("GrantCall.isOpen and checkEligibility")
    void grantCall() {
        GrantCall c = call();
        assertThat(c.isOpen()).isTrue();
        c.setCloseDate(LocalDate.now().minusDays(1));
        assertThat(c.isOpen()).isFalse();

        Applicant student = new Applicant();
        student.setCategory(ApplicantCategory.STUDENT);
        c.setEligibleApplicants(EligibilityScope.FACULTY_ONLY);
        assertThat(c.checkEligibility(student)).isFalse();
        c.setEligibleApplicants(EligibilityScope.ALL);
        assertThat(c.checkEligibility(student)).isTrue();
    }

    /** Legal status changes work; illegal ones throw (State Diagram 01). */
    @Test
    @DisplayName("Application follows State Diagram 01 and rejects illegal transitions")
    void applicationStateMachine() {
        Application a = new Application();
        a.setGrantCall(call());
        a.setBudget(new Budget());
        assertThat(a.validate()).isFalse();
        assertThat(a.validationErrors()).contains("Upload the proposal document.", "Add at least one budget item.");

        a.submit();
        assertThat(a.getStatus()).isEqualTo(AppStatus.SUBMITTED);
        assertThatThrownBy(() -> a.updateStatus(AppStatus.APPROVED)).isInstanceOf(BusinessException.class);
        a.updateStatus(AppStatus.UNDER_REVIEW);
        a.updateStatus(AppStatus.REVISION_REQUESTED);
        assertThat(a.isEditable()).isTrue();
        a.resubmit();
        assertThat(a.getStatus()).isEqualTo(AppStatus.RESUBMITTED);
        assertThat(a.getReviewRound()).isEqualTo(2);
        a.updateStatus(AppStatus.UNDER_REVIEW);
        a.updateStatus(AppStatus.APPROVED);
        assertThatThrownBy(a::withdraw).isInstanceOf(BusinessException.class); // FR-024 only before a final decision
        a.updateStatus(AppStatus.FUND_ALLOCATED);
        a.updateStatus(AppStatus.IN_PROGRESS);
        a.updateStatus(AppStatus.CLOSED);
        assertThatThrownBy(() -> a.updateStatus(AppStatus.IN_PROGRESS)).isInstanceOf(BusinessException.class);
    }

    /** Only allowed file types up to 10 MB pass validateFormat(). */
    @Test
    @DisplayName("Document.validateFormat accepts PDF/DOCX up to 10 MB only")
    void documentFormat() {
        Document d = new Document();
        d.setFileType("pdf");
        d.setFileSizeKB(500);
        assertThat(d.validateFormat()).isTrue();
        d.setFileSizeKB(11 * 1024);
        assertThat(d.validateFormat()).isFalse();
        d.setFileSizeKB(10);
        d.setFileType("exe");
        assertThat(d.validateFormat()).isFalse();
    }

    /** accept / decline / complete follow State Diagram 02; isOverdue() after the due date. */
    @Test
    @DisplayName("ReviewAssignment follows State Diagram 02")
    void assignmentStateMachine() {
        ReviewAssignment ra = new ReviewAssignment();
        ra.setDueDate(LocalDate.now().minusDays(1));
        assertThat(ra.isOverdue()).isTrue();
        assertThatThrownBy(ra::markCompleted).isInstanceOf(BusinessException.class);
        ra.accept();
        ra.markCompleted();
        assertThat(ra.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
        assertThat(ra.isOverdue()).isFalse();

        ReviewAssignment other = new ReviewAssignment();
        other.decline("conflict");
        assertThat(other.getConflictDeclared()).isTrue();
        assertThat(other.getStatus()).isEqualTo(AssignmentStatus.DECLINED);
    }

    /** Scores outside 0..max are rejected; weighted overall score is correct; submit needs all fields. */
    @Test
    @DisplayName("Review: score range, weighted overall score and required fields")
    void review() {
        EvaluationCriterion merit = criterion("EC-01", 10, "40");
        EvaluationCriterion feas = criterion("EC-02", 10, "30");
        EvaluationCriterion impact = criterion("EC-03", 10, "30");
        Review r = new Review();
        assertThatThrownBy(() -> r.addScore(merit, new BigDecimal("12"), null, "S1")).isInstanceOf(BusinessException.class);
        r.addScore(merit, new BigDecimal("8"), null, "S1");
        r.addScore(feas, new BigDecimal("7"), null, "S2");
        assertThatThrownBy(() -> r.submit(List.of(merit, feas, impact))).isInstanceOf(BusinessException.class);
        r.addScore(impact, new BigDecimal("9"), null, "S3");
        r.addScore(impact, new BigDecimal("9"), "replaced", "S4"); // replaces, does not duplicate
        r.setRecommendation(Recommendation.APPROVE);
        r.setComments("ok");
        r.submit(List.of(merit, feas, impact));
        assertThat(r.getScores()).hasSize(3);
        assertThat(r.getOverallScore()).isEqualByComparingTo("80.00");
        assertThat(r.getStatus()).isEqualTo(ReviewStatus.SUBMITTED);
    }

    /** reserve() and refund() keep the available balance correct; over-reserving fails. */
    @Test
    @DisplayName("FundPool.reserve / refund keep the available balance consistent")
    void fundPool() {
        FundPool p = new FundPool();
        p.setTotalAmount(new BigDecimal("1250000"));
        p.reserve(new BigDecimal("420000"));
        assertThat(p.getAvailableBalance()).isEqualByComparingTo("830000");
        assertThat(p.hasSufficientFunds(new BigDecimal("900000"))).isFalse();
        assertThatThrownBy(() -> p.reserve(new BigDecimal("900000"))).isInstanceOf(BusinessException.class);
        p.refund(new BigDecimal("210000"));
        assertThat(p.getAvailableBalance()).isEqualByComparingTo("1040000");
    }

    /** Test helper: a criterion with id, max score and weightage. */
    static EvaluationCriterion criterion(String id, int max, String weight) {
        EvaluationCriterion c = new EvaluationCriterion();
        c.setCriterionId(id);
        c.setName(id);
        c.setMaxScore(max);
        c.setWeightage(new BigDecimal(weight));
        return c;
    }
}
