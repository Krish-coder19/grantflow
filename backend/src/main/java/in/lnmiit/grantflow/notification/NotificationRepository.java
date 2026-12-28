/*
 * ======================================================================
 * FILE: NotificationRepository.java
 * Spring Data JPA repository for Notification. Two custom @Modifying queries run a bulk
 * UPDATE / DELETE directly in the database.
 * ======================================================================
 */
package in.lnmiit.grantflow.notification;

import in.lnmiit.grantflow.common.enums.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/** IRepository for Notification (A5 Data Access Layer). */
public interface NotificationRepository extends JpaRepository<Notification, String> {

    /** A user's latest 100 notifications. */
    List<Notification> findTop100ByRecipient_UserIdOrderByCreatedAtDesc(String userId);

    /** Number of unread notifications of a user. */
    long countByRecipient_UserIdAndIsReadFalse(String userId);

    /**
     * True if the same kind of notification about the same item was already sent since a time
     * (prevents duplicate daily reminders).
     */
    boolean existsByRecipient_UserIdAndTypeAndReferenceIdAndCreatedAtAfter(
            String userId, NotificationType type, String referenceId, LocalDateTime after);

    /** Bulk: marks all of a user's unread notifications as read. */
    @Modifying
    @Query("update Notification n set n.isRead = true where n.recipient.userId = :userId and n.isRead = false")
    int markAllRead(@Param("userId") String userId);

    /** Bulk: deletes all notifications of a user (used when a user's role is changed). */
    @Modifying
    @Query("delete from Notification n where n.recipient.userId = :userId")
    void deleteAllForUser(@Param("userId") String userId);
}
