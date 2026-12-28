/*
 * ======================================================================
 * FILE: NotificationType.java
 * Enum: the kind of event a Notification is about. Every NotificationService.notify(...)
 * call passes one of these. To send a new kind of notification, add a value here and
 * call notifications.notify(user, NotificationType.NEW_VALUE, message, referenceId).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Notification type (A4 §1.5) + types needed by FR-040, FR-041, FR-042. */
public enum NotificationType {
    SUBMISSION_CONFIRMATION,
    REVIEW_ASSIGNED,
    REVIEW_SUBMITTED,
    FUNDS_ALLOCATED,
    ALL_REVIEWS_COMPLETE,
    DECISION_RECORDED,
    REVISION_REQUESTED,
    APPLICATION_RESUBMITTED,
    APPLICATION_WITHDRAWN,
    ENDORSEMENT_REQUESTED,
    ENDORSEMENT_RECORDED,
    FUNDS_DISBURSED,
    PROGRESS_SUBMITTED,
    PROGRESS_REVIEWED,
    FINAL_REPORT_SUBMITTED,
    FINAL_REPORT_REVIEWED,
    GRANT_CLOSED,
    DEADLINE_REMINDER,
    ACCOUNT_UPDATED
}
