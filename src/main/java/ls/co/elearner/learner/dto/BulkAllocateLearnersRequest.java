package ls.co.elearner.learner.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BulkAllocateLearnersRequest(
        @NotEmpty List<Long> learnerIds,
        @Size(max = 120) String performedBy
) {
}
