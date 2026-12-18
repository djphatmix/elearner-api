package ls.co.elearner.quiz.dto;

public record QuizResultsLearnerResponse(
        Long learnerId,
        String name,
        String firstName,
        String lastName,
        /** A data URL for their avatar, or null to show initials. */
        String photo,
        String classLabel,
        String status,
        /** Attempts the learner has finished. */
        int attempts,
        /** Their latest finished attempt, which the figures above are based on; null if they have not finished one. */
        Latest latest,
        /** Taking clearly longer per question than the other learners who finished. */
        boolean slow) {

    public record Latest(String completedAt, int correct, int total, int percent, long totalMs, long averageMs) {
    }
}
