package ls.co.elearner.learner.dto;

import java.util.List;

public record LearnerResponse(
        List<LearnerListItemResponse> learners,
        long total,
        int pageNumber,
        int pageSize
) {
}
