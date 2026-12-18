package ls.co.elearner.quiz.dto;

/**
 * One multiple choice question, stored as JSON inside a {@code Quiz} or a {@code QuizAttempt}'s own copy.
 * {@code difficulty} is one of simple, moderate, advanced, or null for quizzes saved before it was tracked.
 */
public record QuizQuestionData(String text, java.util.List<String> options, Integer correctIndex, String explanation, String difficulty) {
}
