/*
 * ======================================================================
 * FILE: AuthAndAdminApiTest.java
 * TEST: login, logout, registration, user management and grant call management through
 * the real REST API (FR-001 to FR-006, FR-041). Each @Test is described by its @DisplayName.
 * ======================================================================
 */
package in.lnmiit.grantflow;

import com.fasterxml.jackson.databind.JsonNode;
import in.lnmiit.grantflow.support.ApiTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** FR-001..006, UC-001, UC-002, UC-019, FR-041 over the REST API. */
class AuthAndAdminApiTest extends ApiTestBase {

    /** Correct login returns a token; wrong e-mail or password give the same generic error. */
    @Test
    @DisplayName("FR-001/002: login works and failures never reveal whether the e-mail exists")
    void loginAndFailure() throws Exception {
        Response ok = post(null, "/api/auth/login", Map.of("email", "admin@lnmiit.ac.in", "password", PASSWORD));
        assertThat(ok.status()).isEqualTo(200);
        assertThat(ok.body().get("user").get("role").asText()).isEqualTo("ADMIN");
        assertThat(ok.body().get("user").has("passwordHash")).isFalse();

        Response wrongPw = post(null, "/api/auth/login", Map.of("email", "admin@lnmiit.ac.in", "password", "nope"));
        Response noUser = post(null, "/api/auth/login", Map.of("email", "ghost@lnmiit.ac.in", "password", "nope"));
        assertThat(wrongPw.status()).isEqualTo(401);
        assertThat(wrongPw.message()).isEqualTo(noUser.message()).isEqualTo("Invalid email or password.");
    }

    /** Checks JSON field names the React frontend depends on (e.g. isOpen, isActive). */
    @Test
    @DisplayName("JSON property names used by the React UI")
    void jsonContract() throws Exception {
        String admin = login("admin@lnmiit.ac.in");
        assertThat(get(admin, "/api/calls").body().get(0).has("isOpen")).isTrue();
        assertThat(get(admin, "/api/users").body().get(0).has("isActive")).isTrue();
        assertThat(get(admin, "/api/notifications/unread-count").body().has("count")).isTrue();
        assertThat(get(admin, "/api/reports/dashboard").body().has("reviewsCompleteAwaitingDecision")).isTrue();
    }

    /** Without a token -> 401; after logout the old token no longer works. */
    @Test
    @DisplayName("NFR-004 + FR-003: protected endpoints need a token and logout ends the session")
    void logout() throws Exception {
        assertThat(get(null, "/api/applications").status()).isEqualTo(401);
        String t = login("dean@lnmiit.ac.in");
        assertThat(get(t, "/api/auth/me").status()).isEqualTo(200);
        post(t, "/api/auth/logout", null);
        assertThat(get(t, "/api/auth/me").status()).isEqualTo(401);
    }

    /** Self-registration always creates an APPLICANT. */
    @Test
    @DisplayName("Self-registration creates an applicant only")
    void register() throws Exception {
        Response r = post(null, "/api/auth/register", Map.of("name", "New Scholar", "email", "scholar@lnmiit.ac.in",
                "password", "Secret123", "contactNumber", "9876543210", "category", "RESEARCHER", "department", "Physics"));
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("user").get("role").asText()).isEqualTo("APPLICANT");
        assertThat(post(null, "/api/auth/register", Map.of("name", "Dup", "email", "scholar@lnmiit.ac.in",
                "password", "Secret123", "contactNumber", "9876543211", "category", "STUDENT")).message()).contains("already exists");
    }

    /** Forgot password: needs the matching contact number; afterwards only the new password works. */
    @Test
    @DisplayName("Forgot password: reset with e-mail + registered contact number")
    void resetPassword() throws Exception {
        post(null, "/api/auth/register", Map.of("name", "Forgetful User", "email", "forgetful@lnmiit.ac.in",
                "password", "OldPass123", "contactNumber", "98290 12345", "category", "STUDENT"));

        Response wrong = post(null, "/api/auth/reset-password", Map.of("email", "forgetful@lnmiit.ac.in",
                "contactNumber", "1111111111", "newPassword", "NewPass123"));
        Response noUser = post(null, "/api/auth/reset-password", Map.of("email", "ghost@lnmiit.ac.in",
                "contactNumber", "9829012345", "newPassword", "NewPass123"));
        assertThat(wrong.status()).isEqualTo(400);
        assertThat(wrong.message()).isEqualTo(noUser.message());

        Response ok = post(null, "/api/auth/reset-password", Map.of("email", "forgetful@lnmiit.ac.in",
                "contactNumber", "9829012345", "newPassword", "NewPass123"));
        assertThat(ok.status()).isEqualTo(200);
        assertThat(post(null, "/api/auth/login", Map.of("email", "forgetful@lnmiit.ac.in", "password", "NewPass123")).status()).isEqualTo(200);
        assertThat(post(null, "/api/auth/login", Map.of("email", "forgetful@lnmiit.ac.in", "password", "OldPass123")).status()).isEqualTo(401);
    }

    /** Admin creates/edits users and changes roles; other roles get 403. */
    @Test
    @DisplayName("FR-004/005: admin creates users and assigns roles; others are refused")
    void userManagement() throws Exception {
        String admin = login("admin@lnmiit.ac.in");
        String applicant = login("anita.sharma@lnmiit.ac.in");
        assertThat(get(applicant, "/api/users").status()).isEqualTo(403);

        Response created = post(admin, "/api/users", Map.of("name", "Prof. New Reviewer", "email", "newrev@lnmiit.ac.in",
                "password", "Reviewer@1", "role", "MENTOR", "department", "CSE"));
        assertThat(created.status()).as(created.toString()).isEqualTo(200);
        String id = created.text("userId");

        // role change while the user has no records (FR-004)
        Response changed = put(admin, "/api/users/" + id, Map.of("name", "Prof. New Reviewer", "email", "newrev@lnmiit.ac.in",
                "role", "REVIEWER", "expertiseAreas", List.of("VLSI"), "maxActiveReviews", 3));
        assertThat(changed.status()).as(changed.toString()).isEqualTo(200);
        assertThat(changed.text("role")).isEqualTo("REVIEWER");
        assertThat(changed.text("userId")).isEqualTo(id);
        String token = login("newrev@lnmiit.ac.in", "Reviewer@1");
        assertThat(get(token, "/api/assignments").status()).isEqualTo(200);

        // deactivated accounts cannot log in and lose access immediately
        post(admin, "/api/users/" + id + "/deactivate", null);
        assertThat(get(token, "/api/assignments").status()).isEqualTo(401);
        assertThat(post(null, "/api/auth/login", Map.of("email", "newrev@lnmiit.ac.in", "password", "Reviewer@1")).status()).isEqualTo(401);

        // an applicant with applications cannot be turned into another role
        String applicantId = get(applicant, "/api/auth/me").text("userId");
        String callId = get(applicant, "/api/calls").body().get(0).get("callId").asText();
        post(applicant, "/api/applications", Map.of("callId", callId));
        Response refused = put(admin, "/api/users/" + applicantId, Map.of("name", "Dr. Anita Sharma",
                "email", "anita.sharma@lnmiit.ac.in", "role", "FINANCE"));
        assertThat(refused.status()).isEqualTo(409);
    }

    /** Admin creates/opens/closes calls; date validation and eligibility rules are enforced. */
    @Test
    @DisplayName("FR-006 / UC-019: grant call management with date validation and eligibility")
    void grantCalls() throws Exception {
        String admin = login("admin@lnmiit.ac.in");
        String student = login("student@lnmiit.ac.in");
        JsonNode criteria = get(admin, "/api/criteria").body();
        String c1 = criteria.get(0).get("criterionId").asText();

        Map<String, Object> bad = Map.of("title", "Faculty Research Call", "openDate", LocalDate.now().toString(),
                "closeDate", LocalDate.now().minusDays(1).toString(), "maxGrantAmount", 300000, "maxDurationMonths", 12,
                "eligibleApplicants", "FACULTY_ONLY", "criterionIds", List.of(c1));
        assertThat(post(admin, "/api/calls", bad).message())
                .isEqualTo("The submission deadline cannot be earlier than the opening date.");

        Map<String, Object> good = new java.util.HashMap<>(bad);
        good.put("closeDate", LocalDate.now().plusDays(2).toString());
        Response call = post(admin, "/api/calls", good);
        assertThat(call.text("status")).isEqualTo("DRAFT");
        String callId = call.text("callId");
        assertThat(get(student, "/api/calls/" + callId).status()).isEqualTo(404);   // drafts are hidden
        assertThat(post(admin, "/api/calls/" + callId + "/open", null).text("status")).isEqualTo("OPEN");

        JsonNode elig = get(student, "/api/calls/" + callId + "/eligibility").body();
        assertThat(elig.get("eligible").asBoolean()).isFalse();
        assertThat(post(student, "/api/applications", Map.of("callId", callId)).message())
                .isEqualTo("You are not eligible for this grant call.");

        // FR-041: a faculty draft in a call that closes within 3 days gets a reminder
        String anita = login("anita.sharma@lnmiit.ac.in");
        String draft = post(anita, "/api/applications", Map.of("callId", callId)).text("applicationId");
        int sent = post(admin, "/api/reports/reminders/run", null).body().get("sent").asInt();
        assertThat(sent).isGreaterThanOrEqualTo(1);
        assertThat(get(anita, "/api/notifications").body().toString()).contains("DEADLINE_REMINDER").contains(draft);
        assertThat(post(admin, "/api/reports/reminders/run", null).body().get("sent").asInt()).isZero(); // once per day

        post(admin, "/api/calls/" + callId + "/close", null);
        assertThat(post(anita, "/api/applications", Map.of("callId", callId)).message())
                .isEqualTo("This grant call is closed. New applications cannot be submitted.");
    }
}
