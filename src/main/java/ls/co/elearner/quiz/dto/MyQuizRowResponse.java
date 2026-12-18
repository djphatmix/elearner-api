package ls.co.elearner.quiz.dto;

public record MyQuizRowResponse(
        Long quizId,
        String subjectName,
        String topic,
        int questionCount,
        String publishedAt,
        String publishedByName,
        /** NEW, IN_PROGRESS or DONE. */
        String status,
        /** The unfinished attempt to continue, if any. */
        Long openAttemptId,
        /** How many times the learner has finished it. */
        int completedCount,
        /** The most recent finished attempt, or null. */
        Latest latest,
        Integer bestPercent) {

    public record Latest(Long attemptId, int correct, int total, int percent, String completedAt) {
    }
}
