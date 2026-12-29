package ls.co.elearner.quiz.dto;

import java.util.List;

public record AttemptResultResponse(
        String state,
        Long attemptId,
        Long quizId,
        String gradeName,
        String subjectName,
        String topic,
        /** 1 for the first go, 2 for the first retake, and so on. */
        int attemptNumber,
        String startedAt,
        String completedAt,
        int correct,
        int answered,
        int total,
        int percent,
        long totalMs,
        /** Total time divided by the number of questions. */
        long averageMs,
        /** The question that took longest, or null. */
        Slowest slowest,
        /** Only difficulties the quiz has questions for; empty for older quizzes with no ratings. */
        List<DifficultyStatResponse> byDifficulty,
        List<AttemptResultQuestionResponse> questions,
        /** True for a practise quiz whose results have not been viewed yet; always false for teacher quizzes. */
        boolean retakeAllowed) {

    public record Slowest(int number, long durationMs) {
    }
}
