/*
 * ======================================================================
 * FILE: GrantLifecycleApiTest.java
 * TEST: end-to-end walk through the whole grant life-cycle over the REST API, logged in
 * as the real demo users: draft -> submit -> review -> revision -> resubmit -> approve ->
 * allocate -> release -> progress -> final report -> close, checking business rules on the
 * way. Also tests rejection, withdrawal, budget cap and ownership rules.
 * ======================================================================
 */
package in.lnmiit.grantflow;

import com.fasterxml.jackson.databind.JsonNode;
import in.lnmiit.grantflow.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end walk through the complete grant life-cycle (A2 §17 / A5 State Diagram 01) over the real REST API:
 * Draft -> Submitted -> Under Review -> Revision Requested -> Resubmitted -> Under Review -> Approved ->
 * Fund Allocated -> In Progress -> Closed, checking the business rules on the way.
 */
class GrantLifecycleApiTest extends ApiTestBase {

    String applicant, mentor, reviewer1, reviewer2, admin, finance, dean;
    String callId, poolId, reviewer1Id, reviewer2Id, mentorId;

    /** Runs before each test: logs in all demo users and finds the open call / reviewer ids. */
    @BeforeEach
    void loginEveryone() throws Exception {
        applicant = login("anita.sharma@lnmiit.ac.in");
        mentor = login("mentor@lnmiit.ac.in");
        reviewer1 = login("reviewer1@lnmiit.ac.in");
        reviewer2 = login("reviewer2@lnmiit.ac.in");
        admin = login("admin@lnmiit.ac.in");
        finance = login("finance@lnmiit.ac.in");
        dean = login("dean@lnmiit.ac.in");
        callId = get(applicant, "/api/calls").body().get(0).get("callId").asText();
        poolId = get(finance, "/api/fund-pools").body().get(0).get("poolId").asText();
        reviewer1Id = get(reviewer1, "/api/auth/me").text("userId");
        reviewer2Id = get(reviewer2, "/api/auth/me").text("userId");
        mentorId = get(mentor, "/api/auth/me").text("userId");
    }

    /** Test helper: builds a draft body with a title and budget items of the given amounts. */
    Map<String, Object> draft(String title, long... amounts) {
        List<Map<String, Object>> items = new java.util.ArrayList<>();
        String[] cats = {"EQUIPMENT", "MANPOWER", "TRAVEL", "CONSUMABLES"};
        for (int i = 0; i < amounts.length; i++) {
            items.add(Map.of("category", cats[i % cats.length], "description", "Item " + (i + 1), "amount", amounts[i], "yearNo", 1));
        }
        return Map.of("title", title, "abstractText", "Abstract", "objectives", "Objectives", "methodology", "Method",
                "researchArea", "IoT Sensing", "durationMonths", 12, "mentorId", mentorId,
                "budgetJustification", "Needed for deployment", "budgetItems", items,
                "coInvestigators", List.of(Map.of("name", "Dr. Rahul Verma", "email", "rahul@lnmiit.ac.in",
                        "institution", "Dept. of Electronics", "roleInProject", "Field deployment lead")));
    }

    /** Test helper: creates, fills, uploads a proposal and submits an application; returns its id. */
    String newSubmittedApplication(String title) throws Exception {
        String id = post(applicant, "/api/applications", Map.of("callId", callId)).text("applicationId");
        assertThat(put(applicant, "/api/applications/" + id, draft(title, 250000, 120000, 50000)).status()).isEqualTo(200);
        assertThat(upload(applicant, "/api/applications/" + id + "/documents", "proposal.pdf", "PROPOSAL", 2048).status()).isEqualTo(200);
        assertThat(post(applicant, "/api/applications/" + id + "/submit", null).status()).isEqualTo(200);
        return id;
    }

    /** The complete happy path plus many rule checks (see the comments inside). */
    @Test
    @DisplayName("Full life-cycle: draft to closed grant, through revision, review, decision, funding and progress")
    void fullLifecycle() throws Exception {
        // ---------- UC-003 create draft; UC-004 submit validation (BR-002)
        Response created = post(applicant, "/api/applications", Map.of("callId", callId));
        assertThat(created.status()).isEqualTo(200);
        String app = created.text("applicationId");
        assertThat(app).startsWith("APP-");
        assertThat(created.text("status")).isEqualTo("DRAFT");

        Response early = post(applicant, "/api/applications/" + app + "/submit", null);
        assertThat(early.status()).isEqualTo(400);
        assertThat(early.message()).isEqualTo("Complete all mandatory fields before submission.");
        assertThat(early.body().get("details").toString()).contains("Upload the proposal document.");

        Response saved = put(applicant, "/api/applications/" + app, draft("Low-Cost IoT Soil-Moisture Network", 250000, 120000, 50000));
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body().get("requestedAmount").decimalValue()).isEqualByComparingTo("420000"); // A4 object diagram total

        assertThat(upload(applicant, "/api/applications/" + app + "/documents", "virus.exe", "PROPOSAL", 100).message())
                .isEqualTo("File type/format is not supported.");
        assertThat(upload(applicant, "/api/applications/" + app + "/documents", "proposal.pdf", "PROPOSAL", 4096).status()).isEqualTo(200);
        assertThat(upload(applicant, "/api/applications/" + app + "/documents", "budget_justification.pdf", "BUDGET_JUSTIFICATION", 1024).status()).isEqualTo(200);

        Response submitted = post(applicant, "/api/applications/" + app + "/submit", null);
        assertThat(submitted.status()).as(submitted.toString()).isEqualTo(200);
        assertThat(submitted.text("status")).isEqualTo("SUBMITTED");
        assertThat(submitted.text("submissionDate")).isEqualTo(LocalDate.now().toString());
        assertThat(notificationTypes(applicant)).contains("SUBMISSION_CONFIRMATION");      // FR-038
        assertThat(put(applicant, "/api/applications/" + app, draft("x", 1)).status()).isEqualTo(409); // FR-011

        // ---------- UC-005 mentor endorsement (FR-013)
        assertThat(notificationTypes(mentor)).contains("ENDORSEMENT_REQUESTED");
        Response endorsed = post(mentor, "/api/applications/" + app + "/endorsement", Map.of("endorsed", true, "comments", "Strong proposal"));
        assertThat(endorsed.body().get("endorsement").get("endorsed").asBoolean()).isTrue();

        // ---------- UC-006 assign reviewers (FR-014, FR-039)
        assertThat(post(applicant, "/api/applications/" + app + "/assignments",
                Map.of("reviewerId", reviewer1Id, "dueDate", LocalDate.now().plusDays(7).toString())).status()).isEqualTo(403);
        Response ra1 = post(admin, "/api/applications/" + app + "/assignments",
                Map.of("reviewerId", reviewer1Id, "dueDate", LocalDate.now().plusDays(7).toString()));
        assertThat(ra1.status()).as(ra1.toString()).isEqualTo(200);
        Response ra2 = post(admin, "/api/applications/" + app + "/assignments",
                Map.of("reviewerId", reviewer2Id, "dueDate", LocalDate.now().plusDays(7).toString()));
        assertThat(get(applicant, "/api/applications/" + app).text("status")).isEqualTo("UNDER_REVIEW");
        assertThat(notificationTypes(reviewer1)).contains("REVIEW_ASSIGNED");

        // decision is impossible before any completed review (BR-004)
        Response tooEarly = post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "APPROVED", "approvedAmount", 400000));
        assertThat(tooEarly.status()).isEqualTo(400);
        assertThat(tooEarly.message()).contains("at least one completed review");

        // ---------- UC-007 review: reviewer 2 declares conflict, reviewer 1 reviews
        Response declined = post(reviewer2, "/api/assignments/" + ra2.text("assignmentId") + "/decline", Map.of("reason", "Co-author of applicant"));
        assertThat(declined.text("status")).isEqualTo("DECLINED");
        assertThat(declined.body().get("conflictDeclared").asBoolean()).isTrue();

        String a1 = ra1.text("assignmentId");
        assertThat(put(reviewer1, "/api/assignments/" + a1 + "/review", Map.of()).message())
                .isEqualTo("Accept the assignment before starting the review.");
        assertThat(post(reviewer1, "/api/assignments/" + a1 + "/accept", null).text("status")).isEqualTo("ACCEPTED");
        JsonNode form = get(reviewer1, "/api/assignments/" + a1 + "/review").body();
        assertThat(form.get("criteria")).hasSize(3);
        // reviewer can read the proposal (D5 «use»)
        String docId = get(reviewer1, "/api/applications/" + app).body().get("documents").get(0).get("documentId").asText();
        assertThat(call(reviewer1, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/documents/" + docId + "/download")).status()).isEqualTo(200);

        Map<String, Object> badScore = Map.of("scores", List.of(Map.of("criterionId", form.get("criteria").get(0).get("criterionId").asText(), "score", 11)));
        assertThat(put(reviewer1, "/api/assignments/" + a1 + "/review", badScore).message()).contains("must be between 0 and 10");

        Response incomplete = post(reviewer1, "/api/assignments/" + a1 + "/review/submit",
                Map.of("scores", List.of(score(form, 0, 8)), "recommendation", "REVISE"));
        assertThat(incomplete.status()).isEqualTo(400);
        assertThat(incomplete.message()).isEqualTo("Complete all required review fields before submission.");

        Response review = post(reviewer1, "/api/assignments/" + a1 + "/review/submit", Map.of(
                "scores", List.of(score(form, 0, 8), score(form, 1, 7), score(form, 2, 9)),
                "recommendation", "REVISE", "comments", "Please clarify the sensor calibration plan."));
        assertThat(review.status()).as(review.toString()).isEqualTo(200);
        assertThat(review.body().get("assignment").get("status").asText()).isEqualTo("COMPLETED");
        // 0.8*40 + 0.7*30 + 0.9*30 = 80.00 %
        assertThat(review.body().get("review").get("overallScore").decimalValue()).isEqualByComparingTo("80.00");
        assertThat(notificationTypes(admin)).contains("ALL_REVIEWS_COMPLETE");

        // FR-018 consolidated view
        JsonNode consolidated = get(admin, "/api/applications/" + app + "/reviews/consolidated").body();
        assertThat(consolidated.get("completed").asInt()).isEqualTo(1);
        assertThat(consolidated.get("declined").asInt()).isEqualTo(1);
        assertThat(consolidated.get("allReviewsComplete").asBoolean()).isTrue();

        // ---------- UC-010 request revision, then resubmit (State Diagram 01 loop)
        assertThat(post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "REVISE")).message())
                .contains("Comments for the applicant are required");
        Response revise = post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "REVISE", "remarks", "Add calibration plan"));
        assertThat(revise.status()).isEqualTo(200);
        JsonNode returned = get(applicant, "/api/applications/" + app).body();
        assertThat(returned.get("status").asText()).isEqualTo("REVISION_REQUESTED");
        assertThat(returned.get("editable").asBoolean()).isTrue();
        assertThat(returned.get("reviewFeedback")).hasSize(1);                     // feedback released
        assertThat(returned.get("reviewFeedback").get(0).get("reviewer").asText()).isEqualTo("Reviewer"); // anonymous
        assertThat(notificationTypes(applicant)).contains("REVISION_REQUESTED");

        put(applicant, "/api/applications/" + app, draft("Low-Cost IoT Soil-Moisture Network (rev. 1)", 250000, 120000, 50000));
        Response resubmitted = post(applicant, "/api/applications/" + app + "/submit", null);
        assertThat(resubmitted.status()).as(resubmitted.toString()).isEqualTo(200);
        assertThat(resubmitted.text("status")).isEqualTo("UNDER_REVIEW");          // reviewers re-notified
        assertThat(resubmitted.body().get("reviewRound").asInt()).isEqualTo(2);

        JsonNode round2 = get(reviewer1, "/api/assignments").body();
        String a2 = null;
        for (JsonNode n : round2) if (n.get("round").asInt() == 2) a2 = n.get("assignmentId").asText();
        assertThat(a2).isNotNull();
        post(reviewer1, "/api/assignments/" + a2 + "/accept", null);
        JsonNode form2 = get(reviewer1, "/api/assignments/" + a2 + "/review").body();
        assertThat(post(reviewer1, "/api/assignments/" + a2 + "/review/submit", Map.of(
                "scores", List.of(score(form2, 0, 9), score(form2, 1, 8), score(form2, 2, 9)),
                "recommendation", "APPROVE", "comments", "Concerns addressed.")).status()).isEqualTo(200);

        // ---------- UC-008 approve (BR-005, BR-013)
        assertThat(post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "APPROVED", "approvedAmount", 900000)).message())
                .contains("cannot exceed the requested amount");
        assertThat(post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "APPROVED", "approvedAmount", 400000)).status())
                .isEqualTo(200);
        JsonNode approved = get(applicant, "/api/applications/" + app).body();
        assertThat(approved.get("status").asText()).isEqualTo("APPROVED");
        assertThat(approved.get("decisions")).hasSize(2);                         // FR-025 every decision kept
        assertThat(notificationTypes(applicant)).contains("DECISION_RECORDED");   // FR-040

        // ---------- UC-011 allocate funds
        JsonNode awaiting = get(finance, "/api/allocations/awaiting").body();
        assertThat(awaiting.toString()).contains(app);
        assertThat(post(finance, "/api/allocations", Map.of("applicationId", app, "poolId", poolId, "amount", 450000)).message())
                .contains("cannot exceed the approved amount");                   // BR-008
        Response alloc = post(finance, "/api/allocations", Map.of("applicationId", app, "poolId", poolId, "amount", 400000));
        assertThat(alloc.status()).as(alloc.toString()).isEqualTo(200);
        assertThat(alloc.text("status")).isEqualTo("PENDING");
        String allocId = alloc.text("allocationId");

        assertThat(post(finance, "/api/allocations/" + allocId + "/approve", Map.of("tranches", List.of(
                Map.of("amount", 100000, "scheduledDate", LocalDate.now().toString())))).message())
                .contains("must add up to the allocated amount");
        Response approvedAlloc = post(finance, "/api/allocations/" + allocId + "/approve", Map.of("tranches", List.of(
                Map.of("amount", 200000, "scheduledDate", LocalDate.now().toString()),
                Map.of("amount", 200000, "scheduledDate", LocalDate.now().plusMonths(6).toString()))));
        assertThat(approvedAlloc.status()).as(approvedAlloc.toString()).isEqualTo(200);
        assertThat(approvedAlloc.text("status")).isEqualTo("APPROVED");
        assertThat(approvedAlloc.text("sanctionOrderNo")).startsWith("SO/");
        assertThat(get(applicant, "/api/applications/" + app).text("status")).isEqualTo("FUND_ALLOCATED");
        assertThat(get(finance, "/api/fund-pools").body().get(0).get("allocatedAmount").decimalValue()).isEqualByComparingTo("400000");
        assertThat(notificationTypes(applicant)).contains("FUNDS_ALLOCATED");

        // ---------- UC-012 release tranche, UC-013 utilization (BR-008, BR-009)
        String tranche1 = approvedAlloc.body().get("disbursements").get(0).get("disbursementId").asText();
        assertThat(post(applicant, "/api/disbursements/" + tranche1 + "/release", null).status()).isEqualTo(403); // BR-009
        Response released = post(finance, "/api/disbursements/" + tranche1 + "/release", null);
        assertThat(released.status()).as(released.toString()).isEqualTo(200);
        assertThat(released.text("status")).isEqualTo("ACTIVE");
        assertThat(released.body().get("disbursements").get(0).get("transactionRef").asText()).startsWith("TXN-");
        assertThat(get(applicant, "/api/applications/" + app).text("status")).isEqualTo("IN_PROGRESS");
        assertThat(notificationTypes(applicant)).contains("FUNDS_DISBURSED");     // FR-042

        assertThat(post(finance, "/api/allocations/" + allocId + "/utilizations",
                Map.of("amount", 500000, "description", "Too much", "date", LocalDate.now().toString())).message())
                .contains("cannot exceed the allocated amount");                  // FR-029
        assertThat(post(finance, "/api/allocations/" + allocId + "/utilizations",
                Map.of("amount", 150000, "description", "Sensor nodes purchased", "date", LocalDate.now().toString())).status())
                .isEqualTo(200);
        JsonNode funds = get(applicant, "/api/applications/" + app + "/funds").body(); // FR-030
        assertThat(funds.get("releasedAmount").decimalValue()).isEqualByComparingTo("200000");
        assertThat(funds.get("utilizedAmount").decimalValue()).isEqualByComparingTo("150000");
        assertThat(get(reviewer1, "/api/applications/" + app + "/funds").status()).isEqualTo(403);

        // ---------- UC-014 / UC-015 progress (FR-032..034, FR-037)
        JsonNode p1 = post(applicant, "/api/applications/" + app + "/milestones",
                Map.of("title", "Deploy 20 nodes", "targetDate", LocalDate.now().plusDays(5).toString())).body();
        String ms = p1.get("milestones").get(0).get("milestoneId").asText();
        JsonNode p2 = post(applicant, "/api/applications/" + app + "/progress",
                Map.of("description", "Nodes deployed in two fields.", "milestoneId", ms, "milestoneAchieved", true)).body();
        assertThat(p2.get("milestones").get(0).get("status").asText()).isEqualTo("ACHIEVED");
        String updateId = p2.get("updates").get(0).get("updateId").asText();
        assertThat(post(reviewer2, "/api/progress/" + updateId + "/review", Map.of("comments", "x")).status()).isEqualTo(403); // declined
        JsonNode reviewed = post(reviewer1, "/api/progress/" + updateId + "/review", Map.of("comments", "Good progress")).body();
        assertThat(reviewed.get("updates").get(0).get("reviewedBy").asText()).isEqualTo("Dr. Meera Iyer");

        // ---------- UC-016 close grant (FR-031, BR-011)
        assertThat(post(admin, "/api/applications/" + app + "/close", null).message())
                .contains("only after the final report has been submitted and accepted");
        post(applicant, "/api/applications/" + app + "/final-report", Map.of("summary", "Network deployed", "outcomes", "Paper submitted"));
        assertThat(post(admin, "/api/applications/" + app + "/final-report/review", Map.of("accepted", false)).message())
                .contains("Explain what must be revised");
        post(admin, "/api/applications/" + app + "/final-report/review", Map.of("accepted", false, "remarks", "Add data summary"));
        assertThat(post(applicant, "/api/applications/" + app + "/final-report",
                Map.of("summary", "Network deployed; data summary added", "outcomes", "Paper submitted")).status()).isEqualTo(200);
        post(admin, "/api/applications/" + app + "/final-report/review", Map.of("accepted", true, "remarks", "Well done"));
        Response closed = post(admin, "/api/applications/" + app + "/close", null);
        assertThat(closed.status()).as(closed.toString()).isEqualTo(200);
        assertThat(closed.text("status")).isEqualTo("CLOSED");
        // the unreleased second tranche is cancelled and its money returns to the pool
        assertThat(get(finance, "/api/fund-pools").body().get(0).get("allocatedAmount").decimalValue()).isEqualByComparingTo("200000");
        assertThat(get(finance, "/api/allocations/" + allocId).text("status")).isEqualTo("CLOSED");
        assertThat(post(applicant, "/api/applications/" + app + "/progress", Map.of("description", "late")).status()).isEqualTo(409); // BR-010

        // ---------- FR-043..047 reports
        assertThat(get(admin, "/api/reports/dashboard").body().get("closedGrants").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(get(dean, "/api/reports/applications").status()).isEqualTo(200);
        assertThat(get(dean, "/api/reports/reviews").status()).isEqualTo(200);
        assertThat(get(finance, "/api/reports/funds").body().get("totalUtilized").decimalValue()).isGreaterThan(java.math.BigDecimal.ZERO);
        assertThat(get(dean, "/api/reports/progress").body().toString()).contains(app);
        assertThat(get(applicant, "/api/reports/dashboard").status()).isEqualTo(403); // BR-012
    }

    /** Rejecting without a reason fails (BR-006); with a reason it works and notifies the applicant. */
    @Test
    @DisplayName("Rejection requires a reason (BR-006) and notifies the applicant")
    void rejection() throws Exception {
        String app = newSubmittedApplication("Rejected idea");
        String ra = post(admin, "/api/applications/" + app + "/assignments",
                Map.of("reviewerId", reviewer1Id, "dueDate", LocalDate.now().plusDays(3).toString())).text("assignmentId");
        post(reviewer1, "/api/assignments/" + ra + "/accept", null);
        JsonNode form = get(reviewer1, "/api/assignments/" + ra + "/review").body();
        post(reviewer1, "/api/assignments/" + ra + "/review/submit", Map.of(
                "scores", List.of(score(form, 0, 2), score(form, 1, 3), score(form, 2, 2)),
                "recommendation", "REJECT", "comments", "Not feasible."));

        assertThat(post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "REJECTED")).message())
                .isEqualTo("A rejection must include a documented reason.");
        assertThat(post(admin, "/api/applications/" + app + "/decision", Map.of("outcome", "REJECTED", "remarks", "Low feasibility")).status())
                .isEqualTo(200);
        assertThat(get(applicant, "/api/applications/" + app).text("status")).isEqualTo("REJECTED");
        assertThat(post(applicant, "/api/applications/" + app + "/withdraw", null).status()).isEqualTo(409); // after final decision
        assertThat(post(finance, "/api/allocations", Map.of("applicationId", app, "poolId", poolId, "amount", 1000)).status())
                .isEqualTo(409);                                                     // BR-007
    }

    /** Withdrawing before a decision works and closes the open review assignment. */
    @Test
    @DisplayName("Withdrawal before a decision (FR-024) cancels open review assignments")
    void withdrawal() throws Exception {
        String app = newSubmittedApplication("Withdrawn idea");
        String ra = post(admin, "/api/applications/" + app + "/assignments",
                Map.of("reviewerId", reviewer2Id, "dueDate", LocalDate.now().plusDays(3).toString())).text("assignmentId");
        Response w = post(applicant, "/api/applications/" + app + "/withdraw", null);
        assertThat(w.text("status")).isEqualTo("WITHDRAWN");
        JsonNode mine = get(reviewer2, "/api/assignments").body();
        for (JsonNode n : mine) if (n.get("assignmentId").asText().equals(ra)) assertThat(n.get("status").asText()).isEqualTo("DECLINED");
    }

    /** An application whose total exceeds the call's max grant cannot be submitted. */
    @Test
    @DisplayName("Budget above the call ceiling cannot be submitted")
    void budgetCap() throws Exception {
        String id = post(applicant, "/api/applications", Map.of("callId", callId)).text("applicationId");
        put(applicant, "/api/applications/" + id, draft("Too expensive", 400000, 200000));
        upload(applicant, "/api/applications/" + id + "/documents", "p.pdf", "PROPOSAL", 100);
        Response r = post(applicant, "/api/applications/" + id + "/submit", null);
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("details").toString()).contains("Total requested amount exceeds the grant limit.");
    }

    /** An applicant cannot open another applicant's application (403). */
    @Test
    @DisplayName("Applicants only see their own applications (NFR-019)")
    void ownership() throws Exception {
        String app = newSubmittedApplication("Private");
        String student = login("student@lnmiit.ac.in");
        assertThat(get(student, "/api/applications/" + app).status()).isEqualTo(403);
        assertThat(get(student, "/api/applications").body().toString()).doesNotContain(app);
        assertThat(get(reviewer2, "/api/applications/" + app).status()).isEqualTo(403); // not assigned
        assertThat(get(dean, "/api/applications/" + app).status()).isEqualTo(200);
    }

    private static Map<String, Object> score(JsonNode form, int idx, int value) {
        return Map.of("criterionId", form.get("criteria").get(idx).get("criterionId").asText(), "score", value, "remark", "");
    }

    private List<String> notificationTypes(String token) throws Exception {
        List<String> out = new java.util.ArrayList<>();
        get(token, "/api/notifications").body().forEach(n -> out.add(n.get("type").asText()));
        return out;
    }
}
