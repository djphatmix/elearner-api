package ls.co.elearner.timetable.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** One lesson slot submitted for a class: a subject in a day/period, optionally already assigned a teacher. */
public record TimetableLessonRequest(
        @NotNull Long periodId,
        @NotBlank String dayOfWeek,
        @NotNull Long subjectId,
        Long teacherId,
        String room
) {
}
