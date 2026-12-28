/*
 * ======================================================================
 * FILE: GrantCallService.java
 * Business logic for grant calls and evaluation criteria (component IGrantCall, UC-019,
 * FR-006). Create/edit/open/close are admin-only (@PreAuthorize) and audit-logged.
 * A call cannot be opened without at least one criterion, and its closeDate cannot be
 * before its openDate (apply()).
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall;

import in.lnmiit.grantflow.audit.AuditService;
import in.lnmiit.grantflow.auth.Applicant;
import in.lnmiit.grantflow.auth.ApplicantRepository;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.CallStatus;
import in.lnmiit.grantflow.common.enums.UserRole;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.grantcall.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** IGrantCall - UC-019 Manage Grant Calls (FR-006) and evaluation criteria. */
@Service
@RequiredArgsConstructor
public class GrantCallService {

    private final GrantCallRepository calls;
    private final EvaluationCriterionRepository criteria;
    private final ApplicantRepository applicants;
    private final IdGenerator ids;
    private final AuditService audit;

    /** Administrators see every call; everyone else sees only published (OPEN / CLOSED) calls. */
    @Transactional(readOnly = true)
    public List<GrantCallDto> list(AuthUser user) {
        List<GrantCall> list = user.is(UserRole.ADMIN)
                ? calls.findAllByOrderByOpenDateDesc()
                : calls.findByStatusInOrderByCloseDateAsc(List.of(CallStatus.OPEN, CallStatus.CLOSED));
        return list.stream().map(GrantCallDto::from).toList();
    }

    /** Returns one call; a DRAFT call is reported as "not found" to non-admins. */
    @Transactional(readOnly = true)
    public GrantCallDto get(AuthUser user, String callId) {
        GrantCall c = load(callId);
        if (c.getStatus() == CallStatus.DRAFT && !user.is(UserRole.ADMIN)) {
            throw BusinessException.notFound("Grant call", callId);
        }
        return GrantCallDto.from(c);
    }

    /** Creates a new call (DRAFT) with an id like GC-2026-01. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public GrantCallDto create(GrantCallRequest req, AuthUser admin) {
        GrantCall c = new GrantCall();
        c.setCallId(ids.next("GC", true, 2));
        apply(c, req);
        calls.save(c);
        audit.log("CALL_CREATED", "GrantCall", c.getCallId(), admin.userId(), c.getTitle());
        return GrantCallDto.from(c);
    }

    /** Edits an existing call's details and selected criteria. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public GrantCallDto update(String callId, GrantCallRequest req, AuthUser admin) {
        GrantCall c = load(callId);
        apply(c, req);
        audit.log("CALL_UPDATED", "GrantCall", callId, admin.userId(), null);
        return GrantCallDto.from(c);
    }

    /** GrantAdministrator.publishCall(c) -> GrantCall.open(). */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public GrantCallDto open(String callId, AuthUser admin) {
        GrantCall c = load(callId);
        if (c.getEvaluationCriteria().isEmpty()) {
            throw BusinessException.badRequest("Add at least one evaluation criterion before opening the call.");
        }
        c.open();
        audit.log("CALL_OPENED", "GrantCall", callId, admin.userId(), null);
        return GrantCallDto.from(c);
    }

    /** Sets the call to CLOSED (no new applications or submissions). */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public GrantCallDto close(String callId, AuthUser admin) {
        GrantCall c = load(callId);
        c.close();
        audit.log("CALL_CLOSED", "GrantCall", callId, admin.userId(), null);
        return GrantCallDto.from(c);
    }

    /** GrantCall.isOpen() and checkEligibility(a) for the current applicant. */
    @Transactional(readOnly = true)
    public EligibilityDto eligibility(String callId, AuthUser user) {
        GrantCall c = load(callId);
        if (!user.is(UserRole.APPLICANT)) {
            return new EligibilityDto(c.isOpen(), false, "Only applicants can apply for grants.");
        }
        Applicant a = applicants.findById(user.userId()).orElseThrow();
        boolean open = c.isOpen();
        boolean eligible = c.checkEligibility(a);
        String message = !open ? "This grant call is closed. New applications cannot be submitted."
                : !eligible ? "You are not eligible for this grant call."
                : "You can apply to this grant call.";
        return new EligibilityDto(open, eligible, message);
    }

    // ------------------------------------------------------------ criteria

    /** All evaluation criteria. */
    @Transactional(readOnly = true)
    public List<CriterionDto> listCriteria() {
        return criteria.findAll().stream().map(CriterionDto::from).toList();
    }

    /** Creates a new criterion (id like EC-04). */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CriterionDto createCriterion(CriterionRequest req) {
        EvaluationCriterion c = new EvaluationCriterion();
        c.setCriterionId(ids.next("EC", false, 2));
        applyCriterion(c, req);
        return CriterionDto.from(criteria.save(c));
    }

    /** Edits a criterion's name, description, max score and weightage. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CriterionDto updateCriterion(String id, CriterionRequest req) {
        EvaluationCriterion c = criteria.findById(id).orElseThrow(() -> BusinessException.notFound("Criterion", id));
        applyCriterion(c, req);
        return CriterionDto.from(c);
    }

    /** Copies the form values onto a criterion. */
    private void applyCriterion(EvaluationCriterion c, CriterionRequest req) {
        c.setName(req.name().trim());
        c.setDescription(req.description());
        c.setMaxScore(req.maxScore());
        c.setWeightage(req.weightage());
    }

    /** UC-019 steps 4-5: enter details and validate them. */
    private void apply(GrantCall c, GrantCallRequest req) {
        if (req.closeDate().isBefore(req.openDate())) {
            throw BusinessException.badRequest("The submission deadline cannot be earlier than the opening date.");
        }
        List<EvaluationCriterion> selected = new ArrayList<>();
        for (String id : req.criterionIds()) {
            selected.add(criteria.findById(id).orElseThrow(() -> BusinessException.notFound("Evaluation criterion", id)));
        }
        c.setTitle(req.title().trim());
        c.setDescription(req.description());
        c.setOpenDate(req.openDate());
        c.setCloseDate(req.closeDate());
        c.setMaxGrantAmount(req.maxGrantAmount());
        c.setMaxDurationMonths(req.maxDurationMonths());
        c.setEligibilityCriteria(req.eligibilityCriteria());
        c.setEligibleApplicants(req.eligibleApplicants());
        c.setEvaluationCriteria(selected);
    }

    /** Loads a call or throws 404. */
    GrantCall load(String callId) {
        return calls.findById(callId).orElseThrow(() -> BusinessException.notFound("Grant call", callId));
    }
}
