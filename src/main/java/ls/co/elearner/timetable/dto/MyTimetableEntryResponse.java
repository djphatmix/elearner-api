package ls.co.elearner.timetable.dto;

import java.time.LocalTime;

public record MyTimetableEntryResponse(
        Long id,
        String dayOfWeek,
        String periodName,
        LocalTime startTime,
        LocalTime endTime,
        String subjectName,
        String teacherName,
        String room
) {
}
