package ls.co.elearner.feedback.dto;

import java.util.List;

public record FeedbackPageResponse(
        List<FeedbackResponse> items,
        long total,
        int page,
        int size
) {
}
