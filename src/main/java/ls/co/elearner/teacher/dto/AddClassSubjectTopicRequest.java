package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddClassSubjectTopicRequest(
        @NotNull Long groupId,
        @NotBlank String name
) {
}
