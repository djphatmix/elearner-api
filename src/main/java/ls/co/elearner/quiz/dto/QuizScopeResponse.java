package ls.co.elearner.quiz.dto;

/** A grade and subject the signed-in teacher teaches, in at least one class of the grade. */
public record QuizScopeResponse(Long gradeId, String gradeName, Long subjectId, String subjectName) {
}
