/*
 * ======================================================================
 * FILE: ApplicationController.java
 * REST endpoints under /api/applications (UC-003 create/edit, UC-004 submit, UC-005
 * endorse, withdraw). Each method just passes the request and the logged-in user
 * (CurrentUser.get()) to ApplicationService, where all rules are checked.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import in.lnmiit.grantflow.application.dto.*;
import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.common.enums.AppStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** HTTP layer for applications. */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService service;

    /** GET /api/applications?status=&callId= - the logged-in user's list (depends on role). */
    @GetMapping
    public List<ApplicationSummaryDto> list(@RequestParam(required = false) AppStatus status,
                                            @RequestParam(required = false) String callId) {
        return service.list(CurrentUser.get(), status, callId);
    }

    /** GET /api/applications/{id} - full details of one application (access checked). */
    @GetMapping("/{id}")
    public ApplicationDetailDto get(@PathVariable String id) {
        return service.get(id, CurrentUser.get());
    }

    /** UC-003 - body: {"callId": "GC-2026-01"} */
    @PostMapping
    public ApplicationDetailDto create(@RequestBody Map<String, String> body) {
        return service.create(body.get("callId"), CurrentUser.get());
    }

    /** PUT /api/applications/{id} - save the form (details, budget items, co-investigators). */
    @PutMapping("/{id}")
    public ApplicationDetailDto saveDraft(@PathVariable String id, @Valid @RequestBody ApplicationRequest req) {
        return service.saveDraft(id, req, CurrentUser.get());
    }

    /** POST /api/applications/{id}/submit - validate and submit (or resubmit after revision). */
    @PostMapping("/{id}/submit")
    public ApplicationDetailDto submit(@PathVariable String id) {
        return service.submit(id, CurrentUser.get());
    }

    /** POST /api/applications/{id}/withdraw - applicant withdraws before a final decision. */
    @PostMapping("/{id}/withdraw")
    public ApplicationDetailDto withdraw(@PathVariable String id) {
        return service.withdraw(id, CurrentUser.get());
    }

    /** POST /api/applications/{id}/endorsement - mentor endorses or comments. */
    @PostMapping("/{id}/endorsement")
    public ApplicationDetailDto endorse(@PathVariable String id, @Valid @RequestBody EndorsementRequest req) {
        return service.endorse(id, req, CurrentUser.get());
    }
}
