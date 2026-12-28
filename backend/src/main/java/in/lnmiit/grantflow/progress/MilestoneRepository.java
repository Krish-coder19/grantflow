/*
 * ======================================================================
 * FILE: MilestoneRepository.java
 * Spring Data JPA repository for Milestone.
 * ======================================================================
 */
package in.lnmiit.grantflow.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import in.lnmiit.grantflow.common.enums.MilestoneStatus;

import java.time.LocalDate;
import java.util.List;

/** IRepository for Milestone (A5 Data Access Layer). */
public interface MilestoneRepository extends JpaRepository<Milestone, String> {

    /** Milestones of a project, earliest target date first. */
    List<Milestone> findByApplication_ApplicationIdOrderByTargetDateAsc(String applicationId);

    /** Milestones in a status due on or before a date (ReminderService). */
    List<Milestone> findByStatusAndTargetDateLessThanEqual(MilestoneStatus status, LocalDate date);
}
