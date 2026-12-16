package ls.co.elearner.grade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateGradesBulkRequest(
        @NotNull Long accountId,
        @NotEmpty List<@NotBlank @Size(max = 80) String> names,
        boolean multiGrouped
) {
}
