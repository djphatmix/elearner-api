package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ls.co.elearner.assessment.entity.AssessmentKind;
import ls.co.elearner.quiz.dto.MyQuizRowResponse;

public record LearnerAssessmentsResponse(
        List<SubjectSummaryDto> subjects,
        List<AssessmentItemDto> assessments,
        List<AssessmentMarkDto> marks) {

    public record AssessmentItemDto(
            Long assessmentId,
            Long quizId,
            Long subjectId,
            String subjectName,
            String title,
            AssessmentKind kind,
            LocalDate dueDate,
            BigDecimal maxScore,
            String status,
            BigDecimal score,
            BigDecimal percent,
            String attemptStatus,
            Long openAttemptId,
            Integer completedCount,
            MyQuizRowResponse.Latest latest,
            Integer bestPercent,
            String publishedByName) {
    }

    public record SubjectSummaryDto(
            Long subjectId,
            String subjectName,
            BigDecimal learnerAverage,
            BigDecimal classAverage,
            Integer position,
            Integer classSize) {
    }

    public record AssessmentMarkDto(
            Long assessmentId,
            Long subjectId,
            String subjectName,
            String title,
            AssessmentKind kind,
            LocalDate dueDate,
            BigDecimal maxScore,
            BigDecimal score,
            BigDecimal percent,
            BigDecimal classAveragePercent) {
    }
}
