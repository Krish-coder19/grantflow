/*
 * ======================================================================
 * FILE: GrantCallController.java
 * REST endpoints for grant calls (/api/calls) and evaluation criteria (/api/criteria).
 * Admin-only rules are enforced in GrantCallService with @PreAuthorize.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall;

import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.grantcall.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** HTTP layer for grant calls and criteria. */
@RestController
@RequiredArgsConstructor
public class GrantCallController {

    private final GrantCallService service;

    /** GET /api/calls - admins see all calls, others only OPEN/CLOSED ones. */
    @GetMapping("/api/calls")
    public List<GrantCallDto> list() {
        return service.list(CurrentUser.get());
    }

    /** GET /api/calls/{id} - one call (drafts hidden from non-admins). */
    @GetMapping("/api/calls/{id}")
    public GrantCallDto get(@PathVariable String id) {
        return service.get(CurrentUser.get(), id);
    }

    /** GET /api/calls/{id}/eligibility - can the logged-in applicant apply? (button state + message) */
    @GetMapping("/api/calls/{id}/eligibility")
    public EligibilityDto eligibility(@PathVariable String id) {
        return service.eligibility(id, CurrentUser.get());
    }

    /** POST /api/calls - admin creates a call (starts as DRAFT). */
    @PostMapping("/api/calls")
    public GrantCallDto create(@Valid @RequestBody GrantCallRequest req) {
        return service.create(req, CurrentUser.get());
    }

    /** PUT /api/calls/{id} - admin edits a call. */
    @PutMapping("/api/calls/{id}")
    public GrantCallDto update(@PathVariable String id, @Valid @RequestBody GrantCallRequest req) {
        return service.update(id, req, CurrentUser.get());
    }

    /** POST /api/calls/{id}/open - publish the call (needs at least one criterion). */
    @PostMapping("/api/calls/{id}/open")
    public GrantCallDto open(@PathVariable String id) {
        return service.open(id, CurrentUser.get());
    }

    /** POST /api/calls/{id}/close - close the call early. */
    @PostMapping("/api/calls/{id}/close")
    public GrantCallDto close(@PathVariable String id) {
        return service.close(id, CurrentUser.get());
    }

    /** GET /api/criteria - all evaluation criteria. */
    @GetMapping("/api/criteria")
    public List<CriterionDto> criteria() {
        return service.listCriteria();
    }

    /** POST /api/criteria - admin adds a criterion. */
    @PostMapping("/api/criteria")
    public CriterionDto createCriterion(@Valid @RequestBody CriterionRequest req) {
        return service.createCriterion(req);
    }

    /** PUT /api/criteria/{id} - admin edits a criterion. */
    @PutMapping("/api/criteria/{id}")
    public CriterionDto updateCriterion(@PathVariable String id, @Valid @RequestBody CriterionRequest req) {
        return service.updateCriterion(id, req);
    }
}
