/*
 * ======================================================================
 * FILE: Notification.java
 * Entity: one in-app message for one user (table "notifications"), e.g.
 * "Your application APP-2026-0001 was submitted successfully."
 * referenceId is the related object id (application / assignment) so the UI can link to it.
 * Indexed on (recipient_id, isRead) to count unread messages quickly.
 * ======================================================================
 */
package in.lnmiit.grantflow.notification;

import in.lnmiit.grantflow.auth.User;
import in.lnmiit.grantflow.common.enums.Channel;
import in.lnmiit.grantflow.common.enums.NotificationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A4 class 20 - Notification. System-generated message (FR-038..042). */
@Entity
@Table(name = "notifications", indexes = @Index(columnList = "recipient_id, isRead"))
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @Column(length = 20)
    private String notificationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Channel channel = Channel.IN_APP;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private Boolean isRead = false;

    /** Optional link target in the UI, e.g. the related application id. */
    @Column(length = 40)
    private String referenceId;

    /** S12: User [1] receives [0..*] Notification. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    /** + send() : void - stamps creation; in-app delivery = persisting the row (no SMTP in this build). */
    public void send() {
        createdAt = LocalDateTime.now();
        channel = Channel.IN_APP;
    }

    /** + markAsRead() : void */
    public void markAsRead() {
        isRead = true;
    }
}
