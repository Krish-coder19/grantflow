/*
 * ======================================================================
 * FILE: MilestoneStatus.java
 * Enum: status of a project milestone (PENDING until the applicant marks it achieved).
 * ReminderService reminds applicants about PENDING milestones that are due soon.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.enums;

/** Milestone status (added for FR-034). */
public enum MilestoneStatus {
    PENDING,
    ACHIEVED
}
