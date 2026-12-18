package ls.co.elearner.quiz.dto;

import java.util.List;

public record QuizResultsResponse(
        Long quizId,
        String gradeName,
        String subjectName,
        String topic,
        int questionCount,
        QuizPublicationInfoResponse publication,
        /** Learners in the published classes (and anyone who already has an attempt). */
        long learnerCount,
        /** Learners with at least one finished attempt. */
        long completedCount,
        Integer averagePercent,
        /** Average time per question across the learners who finished. */
        Long averageMs,
        List<QuizResultsLearnerResponse> learners,
        List<QuizResultsQuestionResponse> questions,
        /**
         * Learners whose latest finished attempt was taken before the questions were last edited: in the
         * learner table, but left out of the per question figures above since those only make sense for
         * attempts that had the same questions.
         */
        long earlierVersionCount) {
}
