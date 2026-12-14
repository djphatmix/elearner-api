package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TeacherQualificationDto(
        @NotBlank @Size(max = 150) String qualification,
        @Size(max = 150) String institution,
        @Size(max = 150) String fieldOfStudy,
        @Pattern(regexp = "^$|^\\d{4}$", message = "Year completed must be a 4-digit year") String yearCompleted
) {
}
