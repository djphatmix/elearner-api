package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.NotNull;

public record TeacherClassAssignmentRequest(
        @NotNull Long classId,
        @NotNull Long subjectId
) {
}
