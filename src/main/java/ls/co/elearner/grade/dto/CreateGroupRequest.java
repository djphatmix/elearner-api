package ls.co.elearner.grade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGroupRequest(
        @NotBlank @Size(max = 80) String name,
        /** The teacher responsible for this class overall, or null to leave/unset it. */
        Long classTeacherId
) {
}
