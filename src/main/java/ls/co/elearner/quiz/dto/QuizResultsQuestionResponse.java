package ls.co.elearner.quiz.dto;

public record QuizResultsQuestionResponse(
        int number,
        String text,
        String difficulty,
        /** Learners (latest finished attempt) who answered it. */
        int answered,
        int correct,
        /** Of the learners who finished, the share who got it right (an unanswered question counts as wrong). */
        Integer percentCorrect,
        Long averageMs) {
}
