/*
 * ======================================================================
 * FILE: ReportService.java
 * Builds all reports and dashboard figures (read-only, so the whole class is
 * @Transactional(readOnly = true)). Uses Java Streams to group and count data, e.g.
 * Collectors.groupingBy(Application::getStatus, ..., counting()) = "how many per status".
 * Each report has a small record type that becomes its JSON. Access: admin & management
 * (finance can also see the fund report). The frontend can export each table as CSV.
 * ======================================================================
 */
package in.lnmiit.grantflow.report;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationRepository;
import in.lnmiit.grantflow.application.dto.ApplicationSummaryDto;
import in.lnmiit.grantflow.auth.Reviewer;
import in.lnmiit.grantflow.auth.ReviewerRepository;
import in.lnmiit.grantflow.common.enums.*;
import in.lnmiit.grantflow.decision.Decision;
import in.lnmiit.grantflow.decision.DecisionRepository;
import in.lnmiit.grantflow.fund.FundAllocation;
import in.lnmiit.grantflow.fund.FundAllocationRepository;
import in.lnmiit.grantflow.fund.FundPoolRepository;
import in.lnmiit.grantflow.fund.dto.PoolDto;
import in.lnmiit.grantflow.progress.FinalReport;
import in.lnmiit.grantflow.progress.FinalReportRepository;
import in.lnmiit.grantflow.progress.MilestoneRepository;
import in.lnmiit.grantflow.progress.ProgressUpdate;
import in.lnmiit.grantflow.progress.ProgressUpdateRepository;
import in.lnmiit.grantflow.review.Review;
import in.lnmiit.grantflow.review.ReviewAssignment;
import in.lnmiit.grantflow.review.ReviewAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reports and dashboards (FR-043..047, BR-012: only authorised users). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final ApplicationRepository applications;
    private final ReviewAssignmentRepository assignments;
    private final ReviewerRepository reviewers;
    private final DecisionRepository decisions;
    private final FundAllocationRepository allocations;
    private final FundPoolRepository pools;
    private final MilestoneRepository milestones;
    private final ProgressUpdateRepository progressUpdates;
    private final FinalReportRepository finalReports;

    // ------------------------------------------------------------------ FR-043

    /** Application report: totals, counts per status / call / department, total requested, rows. */
    public record ApplicationReport(int total, Map<AppStatus, Long> byStatus, Map<String, Long> byCall,
                                    Map<String, Long> byDepartment, BigDecimal totalRequested,
                                    List<ApplicationSummaryDto> rows) {
    }

    /** FR-043: non-draft applications filtered by status, call and department, with counts. */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    public ApplicationReport applicationReport(AppStatus status, String callId, String department) {
        List<Application> list = applications.search(status, callId).stream()
                .filter(a -> department == null || department.isBlank()
                        || department.equalsIgnoreCase(Objects.toString(a.getApplicant().getDepartment(), "")))
                .toList();
        Map<AppStatus, Long> byStatus = list.stream().collect(Collectors.groupingBy(Application::getStatus,
                () -> new EnumMap<>(AppStatus.class), Collectors.counting()));
        Map<String, Long> byCall = list.stream().collect(Collectors.groupingBy(a -> a.getGrantCall().getTitle(),
                TreeMap::new, Collectors.counting()));
        Map<String, Long> byDept = list.stream().collect(Collectors.groupingBy(
                a -> Objects.toString(a.getApplicant().getDepartment(), "Not specified"), TreeMap::new, Collectors.counting()));
        BigDecimal requested = list.stream().map(Application::getRequestedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ApplicationReport(list.size(), byStatus, byCall, byDept, requested,
                list.stream().map(ApplicationSummaryDto::from).toList());
    }

    // ------------------------------------------------------------------ FR-044

    /**
     * One reviewer's workload: assigned, pending, accepted, completed, declined, overdue,
     * average score and recommendation counts.
     */
    public record ReviewerRow(String reviewerId, String reviewerName, long assigned, long pending, long accepted,
                              long completed, long declined, long overdue, BigDecimal averageScore,
                              Map<Recommendation, Long> recommendations) {
    }

    /** FR-044: one row per reviewer computed from all their assignments and submitted reviews. */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    public List<ReviewerRow> reviewReport() {
        Map<String, List<ReviewAssignment>> byReviewer = assignments.findAll().stream()
                .collect(Collectors.groupingBy(a -> a.getReviewer().getUserId()));
        List<ReviewerRow> rows = new ArrayList<>();
        for (Reviewer r : reviewers.findAll()) {
            List<ReviewAssignment> list = byReviewer.getOrDefault(r.getUserId(), List.of());
            List<Review> submitted = list.stream().map(ReviewAssignment::getReview)
                    .filter(x -> x != null && x.getStatus() == ReviewStatus.SUBMITTED).toList();
            BigDecimal avg = submitted.isEmpty() ? null : submitted.stream().map(Review::getOverallScore)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(submitted.size()), 2, RoundingMode.HALF_UP);
            rows.add(new ReviewerRow(r.getUserId(), r.getName(), list.size(),
                    count(list, AssignmentStatus.PENDING), count(list, AssignmentStatus.ACCEPTED),
                    count(list, AssignmentStatus.COMPLETED), count(list, AssignmentStatus.DECLINED),
                    list.stream().filter(ReviewAssignment::isOverdue).count(), avg,
                    submitted.stream().collect(Collectors.groupingBy(Review::getRecommendation,
                            () -> new EnumMap<>(Recommendation.class), Collectors.counting()))));
        }
        return rows;
    }

    // ------------------------------------------------------------------ FR-045

    /** One allocation in the fund report: approved, allocated, released, utilized, balance. */
    public record FundRow(String allocationId, String applicationId, String title, String applicantName, String poolName,
                          AllocationStatus status, BigDecimal approved, BigDecimal allocated, BigDecimal released,
                          BigDecimal utilized, BigDecimal balance) {
    }

    /** Fund report: all pools plus totals and one row per (non-pending) allocation. */
    public record FundReport(List<PoolDto> pools, BigDecimal totalAllocated, BigDecimal totalReleased,
                             BigDecimal totalUtilized, List<FundRow> rows) {
    }

    /** FR-045: money per grant; balance = released - utilized (money paid out but not yet spent). */
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','MANAGEMENT')")
    public FundReport fundReport() {
        List<FundRow> rows = allocations.findAllByOrderByAllocatedOnDesc().stream()
                .filter(f -> f.getStatus() != AllocationStatus.PENDING)
                .map(f -> {
                    Application a = f.getDecision().getApplication();
                    return new FundRow(f.getAllocationId(), a.getApplicationId(), a.getTitle(), a.getApplicant().getName(),
                            f.getPool().getName(), f.getStatus(), f.getDecision().getApprovedAmount(), f.getAllocatedAmount(),
                            f.getReleasedAmount(), f.getUtilizedAmount(), f.getReleasedAmount().subtract(f.getUtilizedAmount()));
                }).toList();
        return new FundReport(pools.findAllByOrderByFiscalYearDescNameAsc().stream().map(PoolDto::from).toList(),
                sum(rows, FundRow::allocated), sum(rows, FundRow::released), sum(rows, FundRow::utilized), rows);
    }

    // ------------------------------------------------------------------ FR-046

    /**
     * One funded project: milestones done/total, number of updates, last update,
     * final report status, money released and utilized.
     */
    public record ProgressRow(String applicationId, String title, String applicantName, AppStatus status,
                              long milestonesTotal, long milestonesAchieved, long updates, LocalDate lastUpdate,
                              FinalReportStatus finalReport, BigDecimal released, BigDecimal utilized) {
    }

    /** FR-046: progress summary of every funded / in-progress / closed project. */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    public List<ProgressRow> progressReport() {
        List<Application> funded = applications.findByStatusInOrderBySubmissionDateDesc(
                EnumSet.of(AppStatus.FUND_ALLOCATED, AppStatus.IN_PROGRESS, AppStatus.CLOSED));
        return funded.stream().map(a -> {
            var ms = milestones.findByApplication_ApplicationIdOrderByTargetDateAsc(a.getApplicationId());
            var ups = progressUpdates.findByApplication_ApplicationIdOrderBySubmissionDateDescUpdateIdDesc(a.getApplicationId());
            var fr = finalReports.findByApplication_ApplicationId(a.getApplicationId()).map(FinalReport::getStatus).orElse(null);
            var alloc = allocations.findByDecision_Application_ApplicationId(a.getApplicationId());
            return new ProgressRow(a.getApplicationId(), a.getTitle(), a.getApplicant().getName(), a.getStatus(),
                    ms.size(), ms.stream().filter(m -> m.getStatus() == MilestoneStatus.ACHIEVED).count(), ups.size(),
                    ups.isEmpty() ? null : ups.get(0).getSubmissionDate(), fr,
                    alloc.map(FundAllocation::getReleasedAmount).orElse(BigDecimal.ZERO),
                    alloc.map(FundAllocation::getUtilizedAmount).orElse(BigDecimal.ZERO));
        }).toList();
    }

    // ------------------------------------------------------------------ FR-047 / US-014 dashboard

    /** All dashboard numbers in one object. */
    public record Dashboard(long totalApplications, Map<AppStatus, Long> byStatus, long awaitingAssignment,
                            long underReview, long pendingReviews, long overdueReviews, long reviewsCompleteAwaitingDecision,
                            long approved, long rejected, BigDecimal approvalRate, BigDecimal totalApprovedAmount,
                            BigDecimal totalAllocated, BigDecimal totalReleased, BigDecimal totalUtilized,
                            BigDecimal poolBalance, long activeGrants, long closedGrants,
                            List<ApplicationSummaryDto> recentSubmissions) {
    }

    /**
     * FR-047: counts per status, waiting for assignment, pending and overdue reviews, ready
     * for a decision, approval rate (approved / (approved + rejected) x 100), money totals,
     * pool balance, active and closed grants, and the 8 most recent submissions.
     */
    @PreAuthorize("hasAnyRole('ADMIN','MANAGEMENT')")
    public Dashboard dashboard() {
        List<Application> all = applications.search(null, null);
        Map<AppStatus, Long> byStatus = all.stream().collect(Collectors.groupingBy(Application::getStatus,
                () -> new EnumMap<>(AppStatus.class), Collectors.counting()));
        List<ReviewAssignment> ras = assignments.findAll();
        long pendingReviews = ras.stream().filter(a -> a.getStatus() == AssignmentStatus.PENDING
                || a.getStatus() == AssignmentStatus.ACCEPTED).count();
        long overdue = ras.stream().filter(ReviewAssignment::isOverdue).count();

        Map<String, List<ReviewAssignment>> byApp = ras.stream().collect(Collectors.groupingBy(a -> a.getApplication().getApplicationId()));
        long readyForDecision = all.stream().filter(a -> a.getStatus() == AppStatus.UNDER_REVIEW).filter(a -> {
            List<ReviewAssignment> cur = byApp.getOrDefault(a.getApplicationId(), List.of()).stream()
                    .filter(r -> r.getRound() == a.getReviewRound()).toList();
            return cur.stream().anyMatch(r -> r.getStatus() == AssignmentStatus.COMPLETED)
                    && cur.stream().noneMatch(r -> r.getStatus() == AssignmentStatus.PENDING || r.getStatus() == AssignmentStatus.ACCEPTED);
        }).count();

        List<Decision> ds = decisions.findAll();
        long approvedCount = ds.stream().filter(d -> d.getOutcome() == DecisionOutcome.APPROVED).count();
        long rejectedCount = ds.stream().filter(d -> d.getOutcome() == DecisionOutcome.REJECTED).count();
        BigDecimal rate = approvedCount + rejectedCount == 0 ? null
                : BigDecimal.valueOf(approvedCount * 100.0 / (approvedCount + rejectedCount)).setScale(1, RoundingMode.HALF_UP);
        BigDecimal approvedAmount = ds.stream().filter(Decision::isApproved).map(Decision::getApprovedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        FundReport funds = fundReport();
        BigDecimal balance = funds.pools().stream().map(PoolDto::availableBalance).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new Dashboard(all.size(), byStatus,
                byStatus.getOrDefault(AppStatus.SUBMITTED, 0L) + byStatus.getOrDefault(AppStatus.RESUBMITTED, 0L),
                byStatus.getOrDefault(AppStatus.UNDER_REVIEW, 0L), pendingReviews, overdue, readyForDecision,
                approvedCount, rejectedCount, rate, approvedAmount,
                funds.totalAllocated(), funds.totalReleased(), funds.totalUtilized(), balance,
                byStatus.getOrDefault(AppStatus.FUND_ALLOCATED, 0L) + byStatus.getOrDefault(AppStatus.IN_PROGRESS, 0L),
                byStatus.getOrDefault(AppStatus.CLOSED, 0L),
                all.stream().limit(8).map(ApplicationSummaryDto::from).toList());
    }

    /** Counts assignments with a given status. */
    private static long count(List<ReviewAssignment> list, AssignmentStatus s) {
        return list.stream().filter(a -> a.getStatus() == s).count();
    }

    /** Adds up one money column of a list of rows (null values ignored). */
    private static <T> BigDecimal sum(List<T> rows, Function<T, BigDecimal> f) {
        return rows.stream().map(f).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

}
