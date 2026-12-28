/*
 * ======================================================================
 * FILE: ApiTestBase.java
 * TEST SUPPORT: base class for the API tests. Starts the full backend (security,
 * controllers, services) with the in-memory store from InMemoryJpaConfig instead of MySQL,
 * seeds the demo data, and offers helpers (login, get, post, put, upload) that send real
 * HTTP requests through MockMvc (no real server/port needed). Reminder cron is disabled ("-").
 * ======================================================================
 */
package in.lnmiit.grantflow.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Boots the full application on the in-memory store (demo data seeded) and offers small HTTP helpers. */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration",
        "grantflow.storage-dir=target/test-uploads",
        "grantflow.reminder-cron=-"
})
@AutoConfigureMockMvc
@Import(InMemoryJpaConfig.class)
public abstract class ApiTestBase {

    public static final String PASSWORD = "Grant@123";

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;

    /** Logs in a demo user with the demo password and returns the JWT token. */
    protected String login(String email) throws Exception {
        return login(email, PASSWORD);
    }

    /** Logs in with a given password; fails the test if login is not HTTP 200. */
    protected String login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password)))).andReturn();
        if (r.getResponse().getStatus() != 200) {
            throw new AssertionError("login failed for " + email + ": " + r.getResponse().getContentAsString());
        }
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    /** Sends a request (adding the Bearer token if given) and returns status + parsed JSON. */
    protected Response call(String token, MockHttpServletRequestBuilder req) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        MvcResult r = mvc.perform(req).andReturn();
        String body = r.getResponse().getContentAsString();
        String type = r.getResponse().getContentType();
        boolean isJson = type != null && type.contains("json");
        return new Response(r.getResponse().getStatus(), body.isBlank() || !isJson ? null : json.readTree(body));
    }

    /** Sends a GET request. */
    protected Response get(String token, String url) throws Exception {
        return call(token, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url));
    }

    /** Sends a POST request with an optional JSON body. */
    protected Response post(String token, String url, Object body) throws Exception {
        var req = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return call(token, req);
    }

    /** Sends a PUT request with a JSON body. */
    protected Response put(String token, String url, Object body) throws Exception {
        return call(token, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    /** Uploads a fake file of the given size as multipart form data (for document tests). */
    protected Response upload(String token, String url, String fileName, String docType, int sizeBytes) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", fileName, "application/pdf", new byte[sizeBytes]);
        return call(token, multipart(url).file(file).param("docType", docType));
    }

    /** HTTP status code and JSON body of a test request. */
    public record Response(int status, JsonNode body) {
        /** Reads one text field from the JSON body. */
        public String text(String field) {
            return body.get(field).asText();
        }

        /** The "message" field of an error response ("" if none). */
        public String message() {
            return body == null || body.get("message") == null ? "" : body.get("message").asText();
        }

        /** Prints status and body (shown in assertion failure messages). */
        @Override
        public String toString() {
            return status + " " + body;
        }
    }
}
