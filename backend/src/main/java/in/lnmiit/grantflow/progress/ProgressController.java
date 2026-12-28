/*
 * ======================================================================
 * FILE: ProgressController.java
 * REST endpoints for the "Progress" tab of a funded project: milestones, progress
 * updates and their review, the final report and its review, and closing the grant.
 * Every endpoint returns the refreshed ProgressOverviewDto so the tab can redraw.
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.progress.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** HTTP layer for project progress and closure. */
@RestController
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService service;

    /** GET /api/applications/{id}/progress - milestones, updates and final report. */
    @GetMapping("/api/applications/{id}/progress")
    public ProgressOverviewDto overview(@PathVariable String id) {
        return service.overview(id, CurrentUser.get());
    }

    /** POST /api/applications/{id}/milestones - applicant adds a milestone. */
    @PostMapping("/api/applications/{id}/milestones")
    public ProgressOverviewDto addMilestone(@PathVariable String id, @Valid @RequestBody MilestoneRequest req) {
        return service.addMilestone(id, req, CurrentUser.get());
    }

    /** PUT /api/milestones/{id} - applicant edits a milestone. */
    @PutMapping("/api/milestones/{id}")
    public ProgressOverviewDto updateMilestone(@PathVariable String id, @Valid @RequestBody MilestoneRequest req) {
        return service.updateMilestone(id, req, CurrentUser.get());
    }

    /** POST /api/milestones/{id}/achieved - mark a milestone achieved. */
    @PostMapping("/api/milestones/{id}/achieved")
    public ProgressOverviewDto achieve(@PathVariable String id) {
        return service.achieveMilestone(id, CurrentUser.get());
    }

    /** POST /api/applications/{id}/progress - applicant submits a progress update. */
    @PostMapping("/api/applications/{id}/progress")
    public ProgressOverviewDto submit(@PathVariable String id, @Valid @RequestBody ProgressRequest req) {
        return service.submitUpdate(id, req, CurrentUser.get());
    }

    /** POST /api/progress/{id}/review - admin or reviewer comments on an update. */
    @PostMapping("/api/progress/{id}/review")
    public ProgressOverviewDto review(@PathVariable String id, @Valid @RequestBody CommentRequest req) {
        return service.reviewUpdate(id, req, CurrentUser.get());
    }

    /** POST /api/applications/{id}/final-report - applicant submits the final report. */
    @PostMapping("/api/applications/{id}/final-report")
    public ProgressOverviewDto finalReport(@PathVariable String id, @Valid @RequestBody FinalReportRequest req) {
        return service.submitFinalReport(id, req, CurrentUser.get());
    }

    /** POST /api/applications/{id}/final-report/review - admin accepts or asks for revision. */
    @PostMapping("/api/applications/{id}/final-report/review")
    public ProgressOverviewDto reviewFinal(@PathVariable String id, @Valid @RequestBody FinalReportReviewRequest req) {
        return service.reviewFinalReport(id, req, CurrentUser.get());
    }

    /** POST /api/applications/{id}/close - admin closes the grant. */
    @PostMapping("/api/applications/{id}/close")
    public ProgressOverviewDto close(@PathVariable String id) {
        return service.closeGrant(id, CurrentUser.get());
    }
}
