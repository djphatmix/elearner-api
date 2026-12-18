package ls.co.elearner.quiz.dto;

import java.util.List;

/** One published quiz with the learner's history of finished attempts (oldest first) and gradeName added. */
public record MyQuizDetailResponse(
        Long quizId,
        String gradeName,
        String subjectName,
        String topic,
        int questionCount,
        String publishedAt,
        String publishedByName,
        String status,
        Long openAttemptId,
        int completedCount,
        MyQuizRowResponse.Latest latest,
        Integer bestPercent,
        List<MyQuizAttemptRowResponse> history,
        /** How far the unfinished attempt has got, or null when there is none. */
        Open open) {

    public record Open(Long attemptId, String startedAt, int answered, int total) {
    }
}
