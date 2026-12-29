package ls.co.elearner.quiz.dto;

import java.util.List;

/**
 * Replaces a quiz's questions and, when given, its title, grade, subject and attempt policy.
 * A null allowMultipleAttempts leaves the current setting unchanged.
 */
public record UpdateQuizRequest(List<QuizQuestionData> questions, String topic, Long gradeId, Long subjectId,
                                Boolean allowMultipleAttempts) {
}
