/*
 * ======================================================================
 * FILE: NotificationService.java
 * Creates and reads in-app notifications (component INotify, FR-038 to FR-042).
 * Every service calls notify(...) or notifyRole(...) after an important event
 * (submission, assignment, decision, funds, reminders). Delivery = saving a row; the
 * frontend shows it on the Notifications page. To add e-mail, send it from notify().
 * ======================================================================
 */
package in.lnmiit.grantflow.notification;

import in.lnmiit.grantflow.auth.User;
import in.lnmiit.grantflow.auth.UserRepository;
import in.lnmiit.grantflow.common.enums.UserRole;
import in.lnmiit.grantflow.common.enums.NotificationType;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.notification.dto.NotificationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;

/** INotify - creates and delivers in-app notifications (A5 Notification Service, FR-038..042). */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final IdGenerator ids;
    private final UserRepository users;
    private final ObjectProvider<SmtpEmailNotifier> emailNotifier;

    /** Creates and saves one notification for one user (id like N-000123). */
    @Transactional
    public Notification notify(User recipient, NotificationType type, String message, String referenceId) {
        Notification n = new Notification();
        n.setNotificationId(ids.next("N", false, 6));
        n.setRecipient(recipient);
        n.setType(type);
        n.setMessage(message);
        n.setReferenceId(referenceId);
        n.send();
        Notification saved = repository.save(n);
        scheduleEmail(recipient, type, message, referenceId);
        return saved;
    }

    /** Sends the same message to every active user of a role (e.g. all grant administrators). */
    @Transactional
    public void notifyRole(UserRole role, NotificationType type, String message, String referenceId) {
        users.findByRoleOrderByNameAsc(role).stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .forEach(u -> notify(u, type, message, referenceId));
    }

    /** Used by the reminder job so the same reminder is not sent twice in one day. */
    @Transactional(readOnly = true)
    public boolean alreadySentSince(String userId, NotificationType type, String referenceId, LocalDateTime since) {
        return repository.existsByRecipient_UserIdAndTypeAndReferenceIdAndCreatedAtAfter(userId, type, referenceId, since);
    }

    /** User.getNotifications() : List<Notification> */
    @Transactional(readOnly = true)
    public List<NotificationDto> getNotifications(String userId) {
        return repository.findTop100ByRecipient_UserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationDto::from).toList();
    }

    /** Number of unread notifications of a user. */
    @Transactional(readOnly = true)
    public long unreadCount(String userId) {
        return repository.countByRecipient_UserIdAndIsReadFalse(userId);
    }

    /** Marks one notification as read; 403 if it belongs to another user. */
    @Transactional
    public void markAsRead(String userId, String notificationId) {
        Notification n = repository.findById(notificationId)
                .orElseThrow(() -> BusinessException.notFound("Notification", notificationId));
        if (!n.getRecipient().getUserId().equals(userId)) {
            throw BusinessException.forbidden("This notification belongs to another user.");
        }
        n.markAsRead();
    }

    /** Marks all of a user's notifications as read. */
    @Transactional
    public void markAllRead(String userId) {
        repository.markAllRead(userId);
    }

    /**
     * Waits for the database commit before sending mail. This prevents an email from describing
     * a workflow action that later rolls back, while allowing SMTP outages to remain non-fatal.
     */
    private void scheduleEmail(User recipient, NotificationType type, String message, String referenceId) {
        SmtpEmailNotifier notifier = emailNotifier.getIfAvailable();
        if (notifier == null) return;

        Runnable delivery = () -> notifier.send(recipient, type, message, referenceId);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            delivery.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delivery.run();
            }
        });
    }
}
