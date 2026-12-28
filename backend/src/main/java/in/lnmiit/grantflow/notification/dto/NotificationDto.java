/*
 * ======================================================================
 * FILE: NotificationDto.java
 * DTO: a notification as sent to the UI.
 * ======================================================================
 */
package in.lnmiit.grantflow.notification.dto;

import in.lnmiit.grantflow.common.enums.Channel;
import in.lnmiit.grantflow.common.enums.NotificationType;
import in.lnmiit.grantflow.notification.Notification;

import java.time.LocalDateTime;

/** Notification data for screens. */
public record NotificationDto(String notificationId, NotificationType type, String message, Channel channel,
                              LocalDateTime createdAt, Boolean isRead, String referenceId) {

    /** Converts a Notification entity to the DTO. */
    public static NotificationDto from(Notification n) {
        return new NotificationDto(n.getNotificationId(), n.getType(), n.getMessage(), n.getChannel(),
                n.getCreatedAt(), n.getIsRead(), n.getReferenceId());
    }
}
