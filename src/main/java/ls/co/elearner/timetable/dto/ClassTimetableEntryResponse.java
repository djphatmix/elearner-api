package ls.co.elearner.timetable.dto;

public record ClassTimetableEntryResponse(
        Long id,
        Long classId,
        Long periodId,
        String dayOfWeek,
        Long subjectId,
        Long teacherId,
        String room
) {
}
