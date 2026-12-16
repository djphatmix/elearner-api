package ls.co.elearner.learner.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AllocateLearnersRequest(
        @NotEmpty @Valid List<LearnerAllocation> allocations,
        @Size(max = 120) String performedBy
) {

    public record LearnerAllocation(
            @NotNull Long learnerId,
            Long groupId
    ) {
    }
}
