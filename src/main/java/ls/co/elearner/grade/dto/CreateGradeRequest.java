package ls.co.elearner.grade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateGradeRequest(
        @NotNull Long accountId,
        @NotBlank @Size(max = 80) String name,
        boolean multiGrouped
) {
}
