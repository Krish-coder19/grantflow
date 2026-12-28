/*
 * ======================================================================
 * FILE: GrantAdministratorRepository.java
 * Spring Data JPA repository for GrantAdministrator (used to store who assigned / decided).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for GrantAdministrator (A5 Data Access Layer). */
public interface GrantAdministratorRepository extends JpaRepository<GrantAdministrator, String> {
}
