package ls.co.elearner.subject.dto;

import java.time.Instant;
import java.util.List;

public record SubjectResponse(
        Long id,
        Long accountId,
        String code,
        String name,
        String description,
        SubjectWeightingRequest weighting,
        List<String> topics,
        List<Long> gradeIds,
        Instant createdAt,
        String createdBy
) {
}
