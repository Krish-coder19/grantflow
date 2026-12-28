/*
 * ======================================================================
 * FILE: ReviewController.java
 * REST endpoints for reviews. Admin side: assign reviewers, list assignments,
 * consolidated view. Reviewer side: my assignments, accept, decline / declare conflict,
 * open the review form, save draft, submit. Role checks are in ReviewService.
 * ======================================================================
 */
package in.lnmiit.grantflow.review;

import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.review.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** HTTP layer for reviewer assignment and reviews. */
@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService service;

    // ---- administrator
    /** POST /api/applications/{id}/assignments - admin assigns a reviewer with a due date. */
    @PostMapping("/api/applications/{id}/assignments")
    public AssignmentDto assign(@PathVariable String id, @Valid @RequestBody AssignRequest req) {
        return service.assign(id, req, CurrentUser.get());
    }

    /** GET /api/applications/{id}/assignments - all assignments of an application. */
    @GetMapping("/api/applications/{id}/assignments")
    public List<AssignmentDto> forApplication(@PathVariable String id) {
        return service.forApplication(id);
    }

    /** GET /api/applications/{id}/reviews/consolidated - summary of all reviews (FR-018). */
    @GetMapping("/api/applications/{id}/reviews/consolidated")
    public ConsolidatedReviewDto consolidated(@PathVariable String id) {
        return service.consolidated(id);
    }

    // ---- reviewer
    /** GET /api/assignments - the logged-in reviewer's assignments. */
    @GetMapping("/api/assignments")
    public List<AssignmentDto> mine() {
        return service.myAssignments(CurrentUser.get());
    }

    /** POST /api/assignments/{id}/accept - reviewer accepts. */
    @PostMapping("/api/assignments/{id}/accept")
    public AssignmentDto accept(@PathVariable String id) {
        return service.accept(id, CurrentUser.get());
    }

    /** POST /api/assignments/{id}/decline - reviewer declines a PENDING assignment (reason required). */
    @PostMapping("/api/assignments/{id}/decline")
    public AssignmentDto decline(@PathVariable String id, @Valid @RequestBody ReasonRequest req) {
        return service.decline(id, req.reason(), CurrentUser.get());
    }

    /** POST /api/assignments/{id}/conflict - reviewer declares a conflict after accepting. */
    @PostMapping("/api/assignments/{id}/conflict")
    public AssignmentDto conflict(@PathVariable String id, @Valid @RequestBody ReasonRequest req) {
        return service.declareConflict(id, req.reason(), CurrentUser.get());
    }

    /** GET /api/assignments/{id}/review - criteria + saved draft for the review form. */
    @GetMapping("/api/assignments/{id}/review")
    public ReviewFormDto form(@PathVariable String id) {
        return service.form(id, CurrentUser.get());
    }

    /** PUT /api/assignments/{id}/review - save an incomplete review as draft. */
    @PutMapping("/api/assignments/{id}/review")
    public ReviewFormDto saveDraft(@PathVariable String id, @Valid @RequestBody ReviewRequest req) {
        return service.saveDraft(id, req, CurrentUser.get());
    }

    /** POST /api/assignments/{id}/review/submit - submit the completed review. */
    @PostMapping("/api/assignments/{id}/review/submit")
    public ReviewFormDto submit(@PathVariable String id, @Valid @RequestBody ReviewRequest req) {
        return service.submit(id, req, CurrentUser.get());
    }
}
