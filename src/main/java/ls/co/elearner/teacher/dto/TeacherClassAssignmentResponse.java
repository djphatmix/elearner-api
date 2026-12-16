package ls.co.elearner.teacher.dto;

public record TeacherClassAssignmentResponse(
        Long teacherId,
        Long classId,
        String classLabel,
        Long gradeId,
        String gradeName,
        int gradeLevel,
        Long subjectId,
        String subjectName,
        long learnerCount,
        boolean classTeacher
) {
}
