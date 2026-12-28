/*
 * ======================================================================
 * FILE: User.java
 * Abstract base class (JPA entity) for every user account: id, name, email, BCrypt
 * password hash, role, active flag. Table "users".
 * INHERITANCE: JOINED strategy - common columns live in "users"; each role subclass
 * (Applicant, Reviewer, GrantAdministrator, FinanceOfficer, FacultyMentor,
 * InstituteManagement) has its own table joined on user_id. One user = one role.
 * Because it is abstract you never do "new User()"; use UserFactory.newUser(role).
 * ======================================================================
 */
package in.lnmiit.grantflow.auth;

import in.lnmiit.grantflow.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

/**
 * A4 class 1 - User «abstract». Identity and login data common to every user.
 * The role subclasses (G1-G4 + added FacultyMentor / InstituteManagement) are disjoint:
 * one role per user, so JOINED inheritance is used.
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public abstract class User {

    @Id
    @Column(length = 20)
    private String userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(nullable = false)
    private Boolean isActive = true;

    /** A2 §16 "Contact information". */
    @Column(length = 30)
    private String contactNumber;

    private LocalDateTime createdAt;

    /** JPA callback (@PrePersist): sets createdAt automatically when the row is first inserted. */
    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    /** + login() : Boolean - true when the account is active and the password matches (FR-001). */
    public Boolean login(String rawPassword, PasswordEncoder encoder) {
        return Boolean.TRUE.equals(isActive) && encoder.matches(rawPassword, passwordHash);
    }

    /** + updateProfile() : void - only the user-editable fields. */
    public void updateProfile(String name, String contactNumber) {
        if (name != null && !name.isBlank()) this.name = name.trim();
        this.contactNumber = contactNumber;
    }

    // + logout() and + getNotifications() are realised by AuthService.logout() and
    //   NotificationService.getNotifications(user) because they need infrastructure (token store, repository).
}
