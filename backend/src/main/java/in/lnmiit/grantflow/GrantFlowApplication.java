/*
 * ======================================================================
 * FILE: GrantFlowApplication.java
 * Entry point of the Spring Boot backend. Running main() starts an embedded Tomcat
 * server on port 8080 (see application.yml), scans every package under
 * in.lnmiit.grantflow for @Component/@Service/@RestController classes and wires them.
 * - @EnableScheduling turns on the @Scheduled jobs (ReminderService daily 09:00,
 *   TokenRevocationList hourly cleanup).
 * - UserDetailsServiceAutoConfiguration is excluded because login is handled by our
 *   own AuthService + JWT, not by Spring's default in-memory user.
 * ======================================================================
 */
package in.lnmiit.grantflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** GrantFlow - Web-Based Seed Grant Management System (CS314, Team T084). */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class GrantFlowApplication {

    /** Starts the application: mvn spring-boot:run calls this method. */
    public static void main(String[] args) {
        SpringApplication.run(GrantFlowApplication.class, args);
    }
}
