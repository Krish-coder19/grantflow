/*
 * ======================================================================
 * FILE: SmtpEmailNotifier.java
 * Optional SMTP delivery for a notification. It is created only when
 * EMAIL_ENABLED=true, so local development keeps working without a mail server.
 * Mail failures are logged and never undo the business action or its in-app alert.
 * ======================================================================
 */
package in.lnmiit.grantflow.notification;

import in.lnmiit.grantflow.auth.User;
import in.lnmiit.grantflow.common.enums.NotificationType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** Delivers the existing GrantFlow notifications over SMTP when email is enabled. */
@Slf4j
@Service
@ConditionalOnProperty(name = "grantflow.email.enabled", havingValue = "true")
public class SmtpEmailNotifier {

    private final JavaMailSender mailSender;
    private final String from;
    private final String appUrl;

    public SmtpEmailNotifier(JavaMailSender mailSender,
                             @Value("${grantflow.email.from}") String from,
                             @Value("${grantflow.email.app-url}") String appUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.appUrl = appUrl;
    }

    /** Sends plain-text mail so the message remains readable in every mail client. */
    public void send(User recipient, NotificationType type, String message, String referenceId) {
        if (recipient.getEmail() == null || recipient.getEmail().isBlank()) {
            log.warn("Skipping email notification {} for {}: no email address", type, recipient.getUserId());
            return;
        }

        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setFrom(from);
            email.setTo(recipient.getEmail());
            email.setSubject("GrantFlow: " + readableType(type));
            email.setText(body(recipient, message, referenceId));
            mailSender.send(email);
        } catch (Exception ex) {
            // The in-app notification is already persisted; mail outages must not fail the workflow.
            log.error("Could not send {} email notification to {}", type, recipient.getEmail(), ex);
        }
    }

    private String body(User recipient, String message, String referenceId) {
        String reference = referenceId == null || referenceId.isBlank() ? "" : "\n\nReference: " + referenceId;
        return "Hello " + recipient.getName() + ",\n\n" + message + reference
                + "\n\nOpen GrantFlow: " + appUrl + "\n\nThis is an automated message from GrantFlow.";
    }

    private String readableType(NotificationType type) {
        return type.name().toLowerCase().replace('_', ' ');
    }
}
