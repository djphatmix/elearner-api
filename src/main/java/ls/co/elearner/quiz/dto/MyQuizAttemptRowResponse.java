package ls.co.elearner.quiz.dto;

/** One finished attempt in a quiz's history. */
public record MyQuizAttemptRowResponse(
        Long attemptId,
        /** 1 for the first go, 2 for the first retake, and so on. */
        int attemptNumber,
        String startedAt,
        String completedAt,
        int correct,
        int total,
        int percent,
        long totalMs,
        long averageMs) {
}
