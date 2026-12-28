/*
 * ======================================================================
 * FILE: ReportController.java
 * REST endpoints under /api/reports for the Reports page and the dashboards (FR-043 to
 * FR-047). Who may see what is enforced in ReportService (@PreAuthorize, BR-012).
 * ======================================================================
 */
package in.lnmiit.grantflow.report;

import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.notification.ReminderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** HTTP layer for reports and dashboards. */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService service;
    private final ReminderService reminders;

    /** GET /api/reports/applications?status=&callId=&department= - application report (FR-043). */
    @GetMapping("/applications")
    public ReportService.ApplicationReport applications(@RequestParam(required = false) AppStatus status,
                                                        @RequestParam(required = false) String callId,
                                                        @RequestParam(required = false) String department) {
        return service.applicationReport(status, callId, department);
    }

    /** GET /api/reports/reviews - reviewer activity report (FR-044). */
    @GetMapping("/reviews")
    public List<ReportService.ReviewerRow> reviews() {
        return service.reviewReport();
    }

    /** GET /api/reports/funds - fund utilization report (FR-045). */
    @GetMapping("/funds")
    public ReportService.FundReport funds() {
        return service.fundReport();
    }

    /** GET /api/reports/progress - project progress summary (FR-046). */
    @GetMapping("/progress")
    public List<ReportService.ProgressRow> progress() {
        return service.progressReport();
    }

    /** GET /api/reports/dashboard - numbers for the admin / management dashboard (FR-047). */
    @GetMapping("/dashboard")
    public ReportService.Dashboard dashboard() {
        return service.dashboard();
    }

    /** Runs the FR-041 reminder job immediately (useful for demonstrations). */
    @PostMapping("/reminders/run")
    public Map<String, Integer> runReminders() {
        return Map.of("sent", reminders.runNow());
    }
}
