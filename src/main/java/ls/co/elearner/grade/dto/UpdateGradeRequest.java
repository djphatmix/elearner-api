package ls.co.elearner.grade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateGradeRequest(
        @NotBlank @Size(max = 80) String name
) {
}
