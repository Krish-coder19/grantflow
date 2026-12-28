/*
 * ======================================================================
 * FILE: UserRepository.java
 * Spring Data JPA repository for all users (any role). Spring builds the SQL from the
 * method names, e.g. findByEmailIgnoreCase -> WHERE lower(email) = lower(?).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for User (A5 Data Access Layer). */
public interface UserRepository extends JpaRepository<User, String> {

    /** Finds a user by e-mail, ignoring upper/lower case (used at login). */
    java.util.Optional<User> findByEmailIgnoreCase(String email);

    /** True if an account with this e-mail exists (used to keep e-mails unique). */
    boolean existsByEmailIgnoreCase(String email);

    /** All users of one role, sorted by name. */
    java.util.List<User> findByRoleOrderByNameAsc(in.lnmiit.grantflow.common.enums.UserRole role);

    /** All users sorted by name. */
    java.util.List<User> findAllByOrderByNameAsc();
}
