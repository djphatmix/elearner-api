package ls.co.elearner.feedback.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.feedback.entity.FeedbackCategory;

public record FeedbackRequest(
        @NotNull FeedbackCategory category,
        @NotNull @Size(min = 1, max = 10000) String comment
) {
}
