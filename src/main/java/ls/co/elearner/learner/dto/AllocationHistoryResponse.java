package ls.co.elearner.learner.dto;

import java.time.Instant;

public record AllocationHistoryResponse(
        Long id,
        Long learnerId,
        Long previousGroupId,
        String previousGroupName,
        Long newGroupId,
        String newGroupName,
        String allocationMethod,
        String performedBy,
        Instant allocatedAt
) {
}
