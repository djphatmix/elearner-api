package ls.co.elearner.quiz.dto;

import java.util.List;

public record AttemptResultQuestionResponse(
        int number,
        String text,
        List<String> options,
        String difficulty,
        /** The option the learner chose, or null when they left it unanswered. */
        Integer chosenIndex,
        int correctIndex,
        boolean isCorrect,
        /** Total time the question was on screen, over every visit. */
        long durationMs,
        String explanation) {
}
