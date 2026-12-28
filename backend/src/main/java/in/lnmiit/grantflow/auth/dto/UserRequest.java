/*
 * ======================================================================
 * FILE: UserRequest.java
 * DTO: JSON body for admin create/update user (UsersPage.jsx). Holds common fields plus
 * the optional fields of every role; UserFactory.applyProfile() uses only the ones that
 * belong to the chosen role.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.dto;

import in.lnmiit.grantflow.common.enums.ApplicantCategory;
import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Administrator create / update user request (UC-002 Manage Users).
 * password is required on create and optional on update. Role-specific fields are ignored for other roles.
 */
public record UserRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email String email,
        @Size(min = 8, max = 72, message = "must be at least 8 characters") String password,
        @NotNull UserRole role,
        String contactNumber,
        Boolean isActive,
        // Applicant
        ApplicantCategory category, String employeeId, String rollNo, String researchArea,
        // Applicant / FacultyMentor
        String department, String designation,
        // Reviewer
        List<String> expertiseAreas, String institution, Integer maxActiveReviews,
        // GrantAdministrator
        String adminId, String office,
        // FinanceOfficer
        String officerId, String section,
        // FacultyMentor
        String facultyId,
        // InstituteManagement
        String managementId) {
}
