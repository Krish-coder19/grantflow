/*
 * ======================================================================
 * FILE: UserFactory.java
 * Factory (design pattern) that creates the correct User subclass for a role and copies
 * the form fields onto it. Used by UserAdminService when creating a user or changing
 * a user's role. If you add a new role, add a case in BOTH newUser() and applyProfile().
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.auth.dto.UserRequest;
import in.lnmiit.grantflow.common.enums.ApplicantCategory;
import in.lnmiit.grantflow.common.enums.UserRole;

import java.util.ArrayList;

/** Creates the right User subclass for a role and copies role-specific fields onto it. */
public final class UserFactory {

    /** Private constructor: utility class with only static methods, never instantiated. */
    private UserFactory() {
    }

    /**
     * Returns a new, empty object of the subclass that matches the role
     * (e.g. REVIEWER -> new Reviewer()). The switch must cover every UserRole.
     */
    public static User newUser(UserRole role) {
        return switch (role) {
            case APPLICANT -> new Applicant();
            case REVIEWER -> new Reviewer();
            case ADMIN -> new GrantAdministrator();
            case FINANCE -> new FinanceOfficer();
            case MENTOR -> new FacultyMentor();
            case MANAGEMENT -> new InstituteManagement();
        };
    }

    /**
     * Copies common fields (name, lower-cased e-mail, contact, active) and then the
     * role-specific fields, using a Java 21 pattern-matching switch on the subclass.
     */
    public static void applyProfile(User user, UserRequest r) {
        user.setName(r.name().trim());
        user.setEmail(r.email().trim().toLowerCase());
        user.setContactNumber(r.contactNumber());
        if (r.isActive() != null) user.setIsActive(r.isActive());
        switch (user) {
            case Applicant a -> {
                a.setCategory(r.category() != null ? r.category() : ApplicantCategory.FACULTY);
                a.setEmployeeId(r.employeeId());
                a.setRollNo(r.rollNo());
                a.setDepartment(r.department());
                a.setDesignation(r.designation());
                a.setResearchArea(r.researchArea());
            }
            case Reviewer rv -> {
                rv.setExpertiseAreas(r.expertiseAreas() != null ? new ArrayList<>(r.expertiseAreas()) : new ArrayList<>());
                rv.setInstitution(r.institution());
                rv.setMaxActiveReviews(r.maxActiveReviews() != null ? r.maxActiveReviews() : 5);
            }
            case GrantAdministrator g -> {
                g.setAdminId(r.adminId());
                g.setOffice(r.office());
            }
            case FinanceOfficer f -> {
                f.setOfficerId(r.officerId());
                f.setSection(r.section());
            }
            case FacultyMentor m -> {
                m.setFacultyId(r.facultyId());
                m.setDepartment(r.department());
                m.setDesignation(r.designation());
            }
            case InstituteManagement m -> {
                m.setManagementId(r.managementId());
                m.setDesignation(r.designation());
            }
            default -> {
            }
        }
    }
}
