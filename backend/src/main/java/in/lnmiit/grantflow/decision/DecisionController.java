/*
 * ======================================================================
 * FILE: DecisionController.java
 * REST endpoint for recording a decision (admin only, checked in DecisionService).
 * ======================================================================
 */
package in.lnmiit.grantflow.decision;

import in.lnmiit.grantflow.application.dto.ApplicationDetailDto.DecisionInfo;
import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.decision.dto.DecisionRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** HTTP layer for decisions. */
@RestController
@RequiredArgsConstructor
public class DecisionController {

    private final DecisionService service;

    /** POST /api/applications/{id}/decision - body {outcome, approvedAmount, remarks}. */
    @PostMapping("/api/applications/{id}/decision")
    public DecisionInfo record(@PathVariable String id, @Valid @RequestBody DecisionRequest req) {
        return service.record(id, req, CurrentUser.get());
    }
}
