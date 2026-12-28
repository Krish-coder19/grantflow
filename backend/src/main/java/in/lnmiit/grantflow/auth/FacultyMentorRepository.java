/*
 * ======================================================================
 * FILE: FacultyMentorRepository.java
 * Spring Data JPA repository for FacultyMentor (used when an applicant picks a mentor).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for FacultyMentor (A5 Data Access Layer). */
public interface FacultyMentorRepository extends JpaRepository<FacultyMentor, String> {
}
