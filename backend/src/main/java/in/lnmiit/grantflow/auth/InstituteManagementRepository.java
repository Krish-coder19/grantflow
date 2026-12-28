/*
 * ======================================================================
 * FILE: InstituteManagementRepository.java
 * Spring Data JPA repository for InstituteManagement.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for InstituteManagement (A5 Data Access Layer). */
public interface InstituteManagementRepository extends JpaRepository<InstituteManagement, String> {
}
