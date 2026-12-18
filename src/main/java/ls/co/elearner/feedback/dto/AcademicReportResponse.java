package ls.co.elearner.feedback.dto;

import ls.co.elearner.feedback.service.FeedbackReportType;

import java.time.Instant;

public record AcademicReportResponse(
        Long id,
        Long learnerId,
        Long subjectId,
        String subjectName,
        FeedbackReportType reportType,
        String content,
        String authorName,
        Instant createdAt
) {
}
