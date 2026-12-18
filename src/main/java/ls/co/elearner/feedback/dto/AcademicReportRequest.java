package ls.co.elearner.feedback.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ls.co.elearner.feedback.service.FeedbackReportType;

public record AcademicReportRequest(
        @NotNull Long subjectId,
        @NotNull FeedbackReportType reportType,
        @NotBlank String content
) {
}
