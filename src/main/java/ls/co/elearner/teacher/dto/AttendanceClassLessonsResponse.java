package ls.co.elearner.teacher.dto;

import java.util.List;

public record AttendanceClassLessonsResponse(boolean weekend, List<LessonDto> lessons) {

    public record LessonDto(Long periodId, String periodName, String startTime, String endTime,
                            Long subjectId, String subjectName, boolean recorded) {
    }
}
