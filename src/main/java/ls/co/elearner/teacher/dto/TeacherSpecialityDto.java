package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TeacherSpecialityDto(
        @NotNull Long subjectId,
        List<Long> gradeIds
) {
}
