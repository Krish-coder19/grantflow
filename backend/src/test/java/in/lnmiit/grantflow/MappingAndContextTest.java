/*
 * ======================================================================
 * FILE: MappingAndContextTest.java
 * TEST: starts the whole Spring application WITHOUT a real MySQL server and lets Hibernate
 * generate the MySQL table script into target/schema-mysql.sql. It then checks that a
 * "create table" exists for every entity, which proves all JPA mappings are valid.
 * Run all tests with: cd backend && mvn test
 * ======================================================================
 */
package in.lnmiit.grantflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the whole Spring context WITHOUT a database connection: Hibernate builds the metadata for every
 * entity (validating all mappings and JPQL queries) and writes the MySQL DDL to target/schema-mysql.sql.
 * This verifies the design class model maps cleanly to tables even on a machine without MySQL.
 */
@SpringBootTest(properties = {
        "spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect",
        "spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.datasource.hikari.initialization-fail-timeout=-1",
        "spring.datasource.url=jdbc:mysql://127.0.0.1:1/none",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action=create",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.create-target=target/schema-mysql.sql",
        "spring.jpa.properties.hibernate.hbm2ddl.delimiter=;",
        "grantflow.seed-demo-data=false"
})
class MappingAndContextTest {

    /** Asserts that every expected table appears in the generated DDL. */
    @Test
    void contextStartsAndSchemaIsGenerated() throws Exception {
        Path ddl = Path.of("target/schema-mysql.sql");
        assertThat(ddl).exists();
        String sql = Files.readString(ddl);
        for (String table : new String[]{"users", "applicants", "reviewers", "grant_administrators", "finance_officers",
                "faculty_mentors", "institute_management", "grant_calls", "evaluation_criteria", "applications",
                "co_investigators", "budgets", "budget_items", "documents", "review_assignments", "reviews",
                "criterion_scores", "decisions", "fund_pools", "fund_allocations", "disbursements", "utilization_records",
                "milestones", "progress_updates", "final_reports", "notifications", "audit_logs", "mentor_endorsements"}) {
            assertThat(sql).as("table " + table).contains("create table " + table + " ");
        }
    }
}
