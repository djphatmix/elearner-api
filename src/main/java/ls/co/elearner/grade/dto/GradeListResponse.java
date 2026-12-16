package ls.co.elearner.grade.dto;

import java.time.Instant;

public record GradeListResponse(
        Long accountId,
        Long id,
        String name,
        boolean multiGrouped,
        Instant createdAt,
        String createdBy,
        long learnerCount,
        long allocatedLearners,
        long unallocatedLearners
) {
}
