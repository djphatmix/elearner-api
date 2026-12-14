package ls.co.elearner.teacher.dto;

public record TeacherClassAssignmentResponse(
        Long teacherId,
        Long classId,
        String classLabel,
        Long gradeId,
        Long subjectId,
        String subjectName
) {
}
