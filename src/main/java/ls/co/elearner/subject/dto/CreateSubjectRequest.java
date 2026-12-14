package ls.co.elearner.subject.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateSubjectRequest(
        @NotNull Long accountId,
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 80) String name,
        @Size(max = 500) String description,
        List<Long> gradeIds,
        List<String> topics,
        @Valid SubjectWeightingRequest weighting
) {
}
