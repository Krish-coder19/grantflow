/*
 * ======================================================================
 * FILE: Channel.java
 * Enum: how a notification is delivered. Only IN_APP is used now (Notification.send()
 * always sets IN_APP). EMAIL is kept for a future SMTP integration (design ISmtp).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Notification channel (A4 §1.5). Only IN_APP is delivered in this build. */
public enum Channel {
    EMAIL,
    IN_APP
}
