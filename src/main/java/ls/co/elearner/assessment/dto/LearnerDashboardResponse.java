package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ls.co.elearner.assessment.entity.AssessmentKind;

public record LearnerDashboardResponse(
        BigDecimal average,
        Integer position,
        int gradeSize,
        BigDecimal quizAverage,
        List<DashboardSubjectDto> subjects,
        List<DueAssignmentDto> dueAssignments,
        List<UpcomingWorkDto> upcomingWork) {

    public record DashboardSubjectDto(
            Long subjectId,
            String subjectName,
            BigDecimal average,
            BigDecimal classAverage,
            Integer position,
            int classSize) {
    }

    public record DueAssignmentDto(
            Long id,
            String subjectName,
            String title,
            LocalDate dueDate,
            BigDecimal maxMark) {
    }

    public record UpcomingWorkDto(
            Long classId,
            Long subjectId,
            AssessmentKind kind,
            String title,
            LocalDate dueDate) {
    }
}
