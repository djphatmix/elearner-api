package ls.co.elearner.teacher.dto;

public record TimetableEntryResponse(
        Long id,
        Long classId,
        String classLabel,
        Long subjectId,
        String subjectName,
        Long periodId,
        String periodName,
        String startTime,
        String endTime,
        String dayOfWeek,
        String room
) {
}
