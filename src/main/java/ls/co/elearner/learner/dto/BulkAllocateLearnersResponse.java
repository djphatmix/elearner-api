package ls.co.elearner.learner.dto;

import java.util.List;

public record BulkAllocateLearnersResponse(
        List<Long> allocatedLearnerIds,
        List<AllocationFailure> failures
) {
}
