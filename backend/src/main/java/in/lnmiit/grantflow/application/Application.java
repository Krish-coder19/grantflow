/*
 * ======================================================================
 * FILE: Application.java
 * CENTRAL ENTITY of GrantFlow: one seed-grant proposal (table "applications").
 * Holds the proposal text, duration, requested amount, status and review round, and
 * links to: applicant, grant call, optional mentor, Budget (composition), Documents
 * (composition), CoInvestigators (aggregation) and the mentor's endorsement.
 * STATE MACHINE: TRANSITIONS below is State Diagram 01. Every status change goes
 * through updateStatus(), which throws 409 Conflict for an illegal move.
 * VALIDATION: validationErrors() lists everything missing before submission (BR-002).
 * To add a rule for submission, add a check in validationErrors().
 * To allow a new status change, add it to TRANSITIONS.
 * ======================================================================
 */
package in.lnmiit.grantflow.application;

import in.lnmiit.grantflow.auth.Applicant;
import in.lnmiit.grantflow.auth.FacultyMentor;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.DocType;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.document.Document;
import in.lnmiit.grantflow.grantcall.GrantCall;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static in.lnmiit.grantflow.common.enums.AppStatus.*;

/**
 * A4 class 7 - Application. The seed-grant proposal; central entity of all use cases.
 * objectives, methodology and mentor were added for FR-008. The allowed status changes are exactly
 * the transitions of A5 State Diagram 01 (see TRANSITIONS).
 */
@Entity
@Table(name = "applications")
@Getter
@Setter
@NoArgsConstructor
public class Application {

    /** A5 State Diagram 01 - every legal AppStatus transition. */
    private static final Map<AppStatus, Set<AppStatus>> TRANSITIONS = new EnumMap<>(AppStatus.class);

    static {
        TRANSITIONS.put(DRAFT, EnumSet.of(SUBMITTED));
        TRANSITIONS.put(SUBMITTED, EnumSet.of(UNDER_REVIEW, WITHDRAWN));
        TRANSITIONS.put(UNDER_REVIEW, EnumSet.of(APPROVED, REJECTED, REVISION_REQUESTED, WITHDRAWN));
        TRANSITIONS.put(REVISION_REQUESTED, EnumSet.of(RESUBMITTED, WITHDRAWN));
        TRANSITIONS.put(RESUBMITTED, EnumSet.of(UNDER_REVIEW, WITHDRAWN));
        TRANSITIONS.put(APPROVED, EnumSet.of(FUND_ALLOCATED));
        TRANSITIONS.put(FUND_ALLOCATED, EnumSet.of(IN_PROGRESS));
        TRANSITIONS.put(IN_PROGRESS, EnumSet.of(CLOSED));
        TRANSITIONS.put(REJECTED, EnumSet.noneOf(AppStatus.class));
        TRANSITIONS.put(WITHDRAWN, EnumSet.noneOf(AppStatus.class));
        TRANSITIONS.put(CLOSED, EnumSet.noneOf(AppStatus.class));
    }

    @Id
    @Column(length = 20)
    private String applicationId;

    @Column(length = 250)
    private String title;

    @Column(length = 4000)
    private String abstractText;

    @Column(length = 4000)
    private String objectives;

    @Column(length = 4000)
    private String methodology;

    @Column(length = 120)
    private String researchArea;

    private Integer durationMonths;

    /** Kept equal to the budget total (A4 §2.4: totalAmount = requestedAmount). */
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal requestedAmount = BigDecimal.ZERO;

    private LocalDate submissionDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private AppStatus status = DRAFT;

    /** Review round; incremented each time a revised application is resubmitted. */
    @Column(nullable = false)
    private int reviewRound = 1;

    /** S1: Applicant [1] submits [0..*] Application. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id")
    private Applicant applicant;

    /** S2: GrantCall [1] receives [0..*] Application. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "call_id")
    private GrantCall grantCall;

    /** FR-008 mentor (optional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mentor_id")
    private FacultyMentor mentor;

    /** C1: Application [1] ◆ has [1] Budget. */
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    private Budget budget;

    /** C3: Application [1] ◆ has attachments [0..*] Document. */
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("uploadedOn ASC")
    private List<Document> documents = new ArrayList<>();

    /** A2: Application [1] ◇ includes [0..*] CoInvestigator (no cascade delete). */
    @OneToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "application_id")
    private List<CoInvestigator> coInvestigators = new ArrayList<>();

    /** FR-013 mentor endorsement (0..1). */
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "endorsement_id")
    private MentorEndorsement endorsement;

    // ------------------------------------------------------------------ A4 operations

    /** + saveDraft() : void - keeps the application in DRAFT (or in REVISION_REQUESTED while revising). */
    public void saveDraft() {
        if (!isEditable()) {
            throw BusinessException.conflict("This application can no longer be edited in status " + status + ".");
        }
        requestedAmount = budget.calculateTotal();
    }

    /** FR-011 - an application can be modified only in DRAFT or REVISION_REQUESTED. */
    public boolean isEditable() {
        return status == DRAFT || status == REVISION_REQUESTED;
    }

    /** + validate() : Boolean - mandatory fields and documents present (BR-002). */
    public Boolean validate() {
        return validationErrors().isEmpty();
    }

    /** Word limit for the abstract, checked on submission. To change the limit, edit this number (and ABSTRACT_WORDS in ApplicationEditPage.jsx). */
    public static final int MAX_ABSTRACT_WORDS = 10;

    /** The list behind validate(), used for the "missing items" message (UC-004 exception flow). */
    public List<String> validationErrors() {
        List<String> errors = new ArrayList<>();
        if (blank(title)) errors.add("Project title is required.");
        if (blank(abstractText)) errors.add("Abstract is required.");
        else if (abstractText.trim().split("\\s+").length > MAX_ABSTRACT_WORDS) {
            errors.add("Abstract cannot be longer than " + MAX_ABSTRACT_WORDS + " words.");
        }
        if (blank(objectives)) errors.add("Objectives are required.");
        if (blank(methodology)) errors.add("Methodology is required.");
        if (blank(researchArea)) errors.add("Research area is required.");
        if (durationMonths == null || durationMonths < 1) {
            errors.add("Project duration is required.");
        } else if (grantCall != null && durationMonths > grantCall.getMaxDurationMonths()) {
            errors.add("Duration cannot exceed " + grantCall.getMaxDurationMonths() + " months for this call.");
        }
        if (budget == null || budget.getItems().isEmpty()) {
            errors.add("Add at least one budget item.");
        } else {
            if (budget.calculateTotal().signum() <= 0) errors.add("Requested amount must be greater than zero.");
            if (grantCall != null && !budget.validateAgainstCap(grantCall.getMaxGrantAmount())) {
                errors.add("Total requested amount exceeds the grant limit.");
            }
        }
        boolean hasProposal = documents.stream().anyMatch(d -> d.getDocType() == DocType.PROPOSAL);
        if (!hasProposal) errors.add("Upload the proposal document.");
        documents.stream()
                .filter(d -> !d.validateFormat())
                .forEach(d -> errors.add("File type/format is not supported: " + d.getFileName()));
        coInvestigators.stream()
                .filter(c -> !c.validateEmail())
                .forEach(c -> errors.add("Invalid e-mail for co-investigator " + c.getName() + "."));
        return errors;
    }

    /** + submit() : void - DRAFT -> SUBMITTED (callers check validate() and the deadline first). */
    public void submit() {
        requestedAmount = budget.calculateTotal();
        updateStatus(SUBMITTED);
        submissionDate = LocalDate.now();
    }

    /** resubmit() (A5 State Diagram 01): REVISION_REQUESTED -> RESUBMITTED, starting a new review round. */
    public void resubmit() {
        requestedAmount = budget.calculateTotal();
        updateStatus(RESUBMITTED);
        submissionDate = LocalDate.now();
        reviewRound++;
    }

    /** + withdraw() : void - allowed only before a final decision (FR-024). */
    public void withdraw() {
        updateStatus(WITHDRAWN);
    }

    /** + updateStatus(s : AppStatus) : void - enforces State Diagram 01. */
    public void updateStatus(AppStatus s) {
        if (!TRANSITIONS.getOrDefault(status, Set.of()).contains(s)) {
            throw BusinessException.conflict("Cannot change application status from " + status + " to " + s + ".");
        }
        this.status = s;
    }

    /** Links an uploaded Document to this application (sets both sides of the relationship). */
    public void addDocument(Document d) {
        d.setApplication(this);
        documents.add(d);
    }

    /** True if a text field is null, empty or only spaces. */
    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
