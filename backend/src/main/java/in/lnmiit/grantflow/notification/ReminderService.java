/*
 * ======================================================================
 * FILE: ReminderService.java
 * FR-041 deadline reminders. Every day at 09:00 (cron in grantflow.reminder-cron) it sends:
 * 1) applicants with a DRAFT in a call closing within 3 days,
 * 2) reviewers whose review is due within 2 days or overdue,
 * 3) applicants with a PENDING milestone due within 7 days on a funded project.
 * Each reminder is sent at most once per day per item. The admin can also run it now from
 * the dashboard (POST /api/reports/reminders/run). Change the day limits in the constants.
 * ======================================================================
 */
package in.lnmiit.grantflow.notification;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationRepository;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.AssignmentStatus;
import in.lnmiit.grantflow.common.enums.CallStatus;
import in.lnmiit.grantflow.common.enums.MilestoneStatus;
import in.lnmiit.grantflow.common.enums.NotificationType;
import in.lnmiit.grantflow.grantcall.GrantCall;
import in.lnmiit.grantflow.grantcall.GrantCallRepository;
import in.lnmiit.grantflow.progress.Milestone;
import in.lnmiit.grantflow.progress.MilestoneRepository;
import in.lnmiit.grantflow.review.ReviewAssignment;
import in.lnmiit.grantflow.review.ReviewAssignmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;

/**
 * FR-041 Deadline Reminder - runs every morning at 09:00 (and on demand from the admin dashboard).
 * Each reminder is sent at most once per day per item.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderService {

    static final int SUBMISSION_DAYS = 3;
    static final int REVIEW_DAYS = 2;
    static final int MILESTONE_DAYS = 7;

    private final GrantCallRepository calls;
    private final ApplicationRepository applications;
    private final ReviewAssignmentRepository assignments;
    private final MilestoneRepository milestones;
    private final NotificationService notifications;

    /** Runs automatically every morning (@Scheduled cron) and logs how many reminders were sent. */
    @Scheduled(cron = "${grantflow.reminder-cron:0 0 9 * * *}")
    @Transactional
    public void scheduled() {
        int sent = runReminders();
        log.info("Deadline reminder job sent {} reminder(s)", sent);
    }

    /** Admin-only manual run; returns the number of reminders sent. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public int runNow() {
        return runReminders();
    }

    /** Does the three reminder checks described above and returns how many were sent. */
    @Transactional
    public int runReminders() {
        LocalDate today = LocalDate.now();
        int sent = 0;

        // 1. submission deadline - drafts in open calls that close soon
        for (GrantCall c : calls.findByStatus(CallStatus.OPEN)) {
            long days = ChronoUnit.DAYS.between(today, c.getCloseDate());
            if (days < 0 || days > SUBMISSION_DAYS) continue;
            for (Application a : applications.findByGrantCall_CallIdAndStatus(c.getCallId(), AppStatus.DRAFT)) {
                sent += remind(a.getApplicant(), a.getApplicationId(), "Reminder: the grant call \"" + c.getTitle()
                        + "\" closes on " + c.getCloseDate() + ". Your draft " + a.getApplicationId() + " is not submitted yet.");
            }
        }
        // 2. review due dates
        for (ReviewAssignment ra : assignments.findByStatusIn(EnumSet.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED))) {
            long days = ChronoUnit.DAYS.between(today, ra.getDueDate());
            if (days > REVIEW_DAYS) continue;
            String when = days < 0 ? "was due on " + ra.getDueDate() + " (overdue)" : "is due on " + ra.getDueDate();
            sent += remind(ra.getReviewer(), ra.getAssignmentId(), "Reminder: your review of " + ra.getApplication().getApplicationId()
                    + " " + when + ".");
        }
        // 3. progress-report deadlines - milestones coming up
        for (Milestone m : milestones.findByStatusAndTargetDateLessThanEqual(MilestoneStatus.PENDING, today.plusDays(MILESTONE_DAYS))) {
            Application a = m.getApplication();
            if (a.getStatus() != AppStatus.FUND_ALLOCATED && a.getStatus() != AppStatus.IN_PROGRESS) continue;
            sent += remind(a.getApplicant(), m.getMilestoneId(), "Reminder: milestone \"" + m.getTitle() + "\" of "
                    + a.getApplicationId() + " is due on " + m.getTargetDate() + ". Please submit a progress update.");
        }
        return sent;
    }

    /** Sends one reminder unless the user is inactive or already got the same one today. */
    private int remind(in.lnmiit.grantflow.auth.User user, String ref, String message) {
        if (!Boolean.TRUE.equals(user.getIsActive())) return 0;
        if (notifications.alreadySentSince(user.getUserId(), NotificationType.DEADLINE_REMINDER, ref,
                LocalDate.now().atStartOfDay())) return 0;
        notifications.notify(user, NotificationType.DEADLINE_REMINDER, message, ref);
        return 1;
    }
}
