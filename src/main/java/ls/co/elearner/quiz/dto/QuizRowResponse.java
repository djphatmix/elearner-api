package ls.co.elearner.quiz.dto;

import java.time.Instant;
import java.util.List;

public record QuizRowResponse(
        Long id,
        Long gradeId,
        String gradeName,
        Long subjectId,
        String subjectName,
        String topic,
        List<QuizQuestionData> questions,
        String authorName,
        Instant createdAt,
        /** The signed-in teacher saved it, so they may delete it. */
        boolean mine,
        QuizPublicationInfoResponse publication,
        long completedAttempts,
        long openAttempts,
        int revision,
        Instant updatedAt,
        String updatedByName,
        /** Pushed quizzes allow a retake only when this is true. */
        boolean allowMultipleAttempts) {
}
