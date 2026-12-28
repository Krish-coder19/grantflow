/*
 * ======================================================================
 * FILE: NotificationController.java
 * REST endpoints under /api/notifications for the bell icon and Notifications page.
 * A user only ever sees and changes their own notifications.
 * ======================================================================
 */
package in.lnmiit.grantflow.notification;

import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.notification.dto.NotificationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** HTTP layer for notifications. */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    /** GET /api/notifications - the latest 100 notifications of the logged-in user. */
    @GetMapping
    public List<NotificationDto> mine() {
        return service.getNotifications(CurrentUser.id());
    }

    /** GET /api/notifications/unread-count - {"count": n} for the badge on the bell icon. */
    @GetMapping("/unread-count")
    public Map<String, Long> unread() {
        return Map.of("count", service.unreadCount(CurrentUser.id()));
    }

    /** POST /api/notifications/{id}/read - mark one as read. */
    @PostMapping("/{id}/read")
    public void markRead(@PathVariable String id) {
        service.markAsRead(CurrentUser.id(), id);
    }

    /** POST /api/notifications/read-all - mark all of mine as read. */
    @PostMapping("/read-all")
    public void markAllRead() {
        service.markAllRead(CurrentUser.id());
    }
}
