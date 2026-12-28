/*
 * ======================================================================
 * FILE: ProgressOverviewDto.java
 * DTO: everything the Progress tab shows - milestones, updates, final report - plus the
 * canReport / canComment / canClose flags that decide which buttons appear.
 * ======================================================================
 */
package in.lnmiit.grantflow.progress.dto;

import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.FinalReportStatus;
import in.lnmiit.grantflow.common.enums.MilestoneStatus;
import in.lnmiit.grantflow.progress.FinalReport;
import in.lnmiit.grantflow.progress.Milestone;
import in.lnmiit.grantflow.progress.ProgressUpdate;

import java.time.LocalDate;
import java.util.List;

/** Milestones, progress history (FR-037) and final report of one funded project. */
public record ProgressOverviewDto(String applicationId, String title, AppStatus status, boolean canReport,
                                  boolean canComment, boolean canClose,
                                  List<MilestoneDto> milestones, List<UpdateDto> updates, FinalReportDto finalReport) {

    /** One milestone. */
    public record MilestoneDto(String milestoneId, String title, String description, LocalDate targetDate,
                               MilestoneStatus status, LocalDate achievedOn) {
        /** Converts a Milestone entity to the DTO. */
        public static MilestoneDto from(Milestone m) {
            return new MilestoneDto(m.getMilestoneId(), m.getTitle(), m.getDescription(), m.getTargetDate(),
                    m.getStatus(), m.getAchievedOn());
        }
    }

    /** One progress update with any reviewer comments. */
    public record UpdateDto(String updateId, String milestoneId, String milestoneTitle, String description,
                            LocalDate submissionDate, String reviewerComments, String reviewedBy, LocalDate reviewedOn) {
        /** Converts a ProgressUpdate entity to the DTO. */
        public static UpdateDto from(ProgressUpdate u) {
            return new UpdateDto(u.getUpdateId(), u.getMilestone() == null ? null : u.getMilestone().getMilestoneId(),
                    u.getMilestone() == null ? null : u.getMilestone().getTitle(), u.getDescription(),
                    u.getSubmissionDate(), u.getReviewerComments(),
                    u.getReviewedBy() == null ? null : u.getReviewedBy().getName(), u.getReviewedOn());
        }
    }

    /** The final report and its review result. */
    public record FinalReportDto(String reportId, String summary, String outcomes, LocalDate submittedOn,
                                 FinalReportStatus status, String reviewRemarks, LocalDate reviewedOn, String reviewedBy,
                                 String documentId, String documentName) {
        /** Converts a FinalReport entity to the DTO (null if not submitted yet). */
        public static FinalReportDto from(FinalReport r) {
            if (r == null) return null;
            return new FinalReportDto(r.getReportId(), r.getSummary(), r.getOutcomes(), r.getSubmittedOn(), r.getStatus(),
                    r.getReviewRemarks(), r.getReviewedOn(), r.getReviewedBy() == null ? null : r.getReviewedBy().getName(),
                    r.getDocument() == null ? null : r.getDocument().getDocumentId(),
                    r.getDocument() == null ? null : r.getDocument().getFileName());
        }
    }
}
