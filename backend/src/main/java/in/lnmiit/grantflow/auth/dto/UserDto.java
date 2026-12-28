/*
 * ======================================================================
 * FILE: UserDto.java
 * DTO sent to the UI for a user. Never includes the password hash. Role-specific fields
 * are put into the "profile" map so one DTO works for all six roles.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import in.lnmiit.grantflow.auth.*;
import in.lnmiit.grantflow.common.enums.UserRole;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** User data sent to the UI. Never contains the password hash. profile = role-specific attributes. */
public record UserDto(String userId, String name, String email, UserRole role, Boolean isActive,
                      String contactNumber, LocalDateTime createdAt, Map<String, Object> profile) {

    /**
     * Converts a User entity into a UserDto. Hibernate.unproxy() turns a lazy-loaded proxy
     * into the real subclass so the pattern-matching switch can recognise it.
     */
    public static UserDto from(User user) {
        User u = (User) org.hibernate.Hibernate.unproxy(user);
        Map<String, Object> p = new LinkedHashMap<>();
        switch (u) {
            case Applicant a -> {
                p.put("category", a.getCategory());
                p.put("employeeId", a.getEmployeeId());
                p.put("rollNo", a.getRollNo());
                p.put("department", a.getDepartment());
                p.put("designation", a.getDesignation());
                p.put("researchArea", a.getResearchArea());
            }
            case Reviewer r -> {
                p.put("expertiseAreas", r.getExpertiseAreas());
                p.put("institution", r.getInstitution());
                p.put("maxActiveReviews", r.getMaxActiveReviews());
            }
            case GrantAdministrator g -> {
                p.put("adminId", g.getAdminId());
                p.put("office", g.getOffice());
            }
            case FinanceOfficer f -> {
                p.put("officerId", f.getOfficerId());
                p.put("section", f.getSection());
            }
            case FacultyMentor m -> {
                p.put("facultyId", m.getFacultyId());
                p.put("department", m.getDepartment());
                p.put("designation", m.getDesignation());
            }
            case InstituteManagement m -> {
                p.put("managementId", m.getManagementId());
                p.put("designation", m.getDesignation());
            }
            default -> {
            }
        }
        return new UserDto(u.getUserId(), u.getName(), u.getEmail(), u.getRole(), u.getIsActive(),
                u.getContactNumber(), u.getCreatedAt(), p);
    }
}
