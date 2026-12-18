package ls.co.elearner.feedback.dto;

import ls.co.elearner.feedback.entity.FeedbackCategory;

import java.time.Instant;

public record FeedbackResponse(
        Long id,
        Long learnerId,
        FeedbackCategory category,
        String comment,
        Long authorProfileId,
        String authorName,
        boolean editable,
        Instant createdAt,
        Instant updatedAt
) {
}
