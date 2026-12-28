/*
 * ======================================================================
 * FILE: DataSeeder.java
 * Fills an EMPTY database with demo data when the backend starts
 * (one user per role, 3 evaluation criteria, 1 open grant call, 1 fund pool).
 * Runs only if grantflow.seed-demo-data=true and the users table is empty.
 * To change demo users / amounts, edit run(); to reset, DROP DATABASE grantflow and restart.
 * ======================================================================
 */
package in.lnmiit.grantflow.config;

import in.lnmiit.grantflow.auth.*;
import in.lnmiit.grantflow.common.enums.ApplicantCategory;
import in.lnmiit.grantflow.common.enums.CallStatus;
import in.lnmiit.grantflow.common.enums.EligibilityScope;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.fund.FundPool;
import in.lnmiit.grantflow.fund.FundPoolRepository;
import in.lnmiit.grantflow.grantcall.EvaluationCriterion;
import in.lnmiit.grantflow.grantcall.EvaluationCriterionRepository;
import in.lnmiit.grantflow.grantcall.GrantCall;
import in.lnmiit.grantflow.grantcall.GrantCallRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Loads demo data on first start (empty database): one user per role, the A4 sample people
 * (Dr. Anita Sharma, Dr. Rahul Verma), three evaluation criteria, an open grant call and a fund pool.
 * All demo passwords are "Grant@123".
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "grantflow.seed-demo-data", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    public static final String DEMO_PASSWORD = "Grant@123";

    private final UserRepository users;
    private final EvaluationCriterionRepository criteria;
    private final GrantCallRepository calls;
    private final FundPoolRepository pools;
    private final PasswordEncoder encoder;
    private final IdGenerator ids;

    /** Called once by Spring after startup (ApplicationRunner). Skips if users already exist. */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;
        log.info("Empty database - loading GrantFlow demo data (password for all users: {})", DEMO_PASSWORD);

        GrantAdministrator admin = new GrantAdministrator();
        admin.setAdminId("ADM-01");
        admin.setOffice("Office of Research & Development");
        save(admin, "Grant Office Admin", "admin@lnmiit.ac.in");

        FinanceOfficer fin = new FinanceOfficer();
        fin.setOfficerId("FIN-01");
        fin.setSection("Accounts - Research Grants");
        save(fin, "Finance Officer", "finance@lnmiit.ac.in");

        Reviewer r1 = new Reviewer();
        r1.setExpertiseAreas(List.of("IoT Sensing", "Embedded Systems"));
        r1.setInstitution("LNMIIT Jaipur");
        r1.setMaxActiveReviews(5);
        save(r1, "Dr. Meera Iyer", "reviewer1@lnmiit.ac.in");

        Reviewer r2 = new Reviewer();
        r2.setExpertiseAreas(List.of("Machine Learning", "Data Science"));
        r2.setInstitution("IIT Jodhpur");
        r2.setMaxActiveReviews(5);
        save(r2, "Dr. Karan Mehta", "reviewer2@lnmiit.ac.in");

        FacultyMentor mentor = new FacultyMentor();
        mentor.setFacultyId("FAC-210");
        mentor.setDepartment("Electronics & Communication Engg.");
        mentor.setDesignation("Associate Professor");
        save(mentor, "Dr. Rahul Verma", "mentor@lnmiit.ac.in");

        InstituteManagement mgmt = new InstituteManagement();
        mgmt.setManagementId("MGT-01");
        mgmt.setDesignation("Dean, Research");
        save(mgmt, "Dean Research", "dean@lnmiit.ac.in");

        Applicant anita = new Applicant();
        anita.setCategory(ApplicantCategory.FACULTY);
        anita.setEmployeeId("EMP-4471");
        anita.setDepartment("Computer Science & Engg.");
        anita.setDesignation("Assistant Professor");
        anita.setResearchArea("IoT Sensing");
        save(anita, "Dr. Anita Sharma", "anita.sharma@lnmiit.ac.in");

        Applicant student = new Applicant();
        student.setCategory(ApplicantCategory.STUDENT);
        student.setRollNo("24UCS221");
        student.setDepartment("Computer Science & Engg.");
        student.setResearchArea("Machine Learning");
        save(student, "Krish Shah", "student@lnmiit.ac.in");

        EvaluationCriterion merit = criterion("Scientific merit", "Novelty and technical soundness", 10, "40");
        EvaluationCriterion feasibility = criterion("Feasibility", "Can the plan be delivered within time and budget?", 10, "30");
        EvaluationCriterion impact = criterion("Impact", "Expected academic / societal impact", 10, "30");

        GrantCall call = new GrantCall();
        call.setCallId(ids.next("GC", true, 2));
        call.setTitle("Institute Seed Grant 2026-27");
        call.setDescription("Seed funding for early-stage research and student projects at LNMIIT.");
        call.setOpenDate(LocalDate.now().minusDays(15));
        call.setCloseDate(LocalDate.now().plusDays(45));
        call.setMaxGrantAmount(new BigDecimal("500000"));
        call.setMaxDurationMonths(12);
        call.setEligibilityCriteria("Full-time faculty, research scholars and students of LNMIIT.");
        call.setEligibleApplicants(EligibilityScope.ALL);
        call.setStatus(CallStatus.OPEN);
        call.setEvaluationCriteria(List.of(merit, feasibility, impact));
        calls.save(call);

        FundPool pool = new FundPool();
        pool.setPoolId(ids.next("POOL", false, 2));
        pool.setName("Seed Grant FY 2026-27");
        pool.setFiscalYear("2026-27");
        pool.setTotalAmount(new BigDecimal("1250000"));
        pools.save(pool);
    }

    /** Next demo contact number: 9000000001, 9000000002, ... (in the order users are saved below). */
    private int demoPhone = 1;

    /** Gives a demo user an ID, name, email, contact number and the BCrypt-hashed demo password, then saves it. */
    private void save(User u, String name, String email) {
        u.setUserId(ids.next("U"));
        u.setName(name);
        u.setEmail(email);
        u.setContactNumber(String.format("90000000%02d", demoPhone++)); // used by "Forgot password?"
        u.setPasswordHash(encoder.encode(DEMO_PASSWORD));
        users.save(u);
    }

    /** Creates and saves one evaluation criterion (rubric item) with max score and weightage. */
    private EvaluationCriterion criterion(String name, String description, int max, String weight) {
        EvaluationCriterion c = new EvaluationCriterion();
        c.setCriterionId(ids.next("EC", false, 2));
        c.setName(name);
        c.setDescription(description);
        c.setMaxScore(max);
        c.setWeightage(new BigDecimal(weight));
        return criteria.save(c);
    }
}
