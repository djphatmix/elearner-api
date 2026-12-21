package ls.co.elearner.quiz.dto;

import java.util.List;

public record PractiseQuizRowResponse(
        Long id,
        String subjectName,
        List<String> topics,
        String difficulty,
        int questionCount,
        String startedAt,
        String completedAt,
        /** Null until the quiz is submitted. */
        Integer percent) {
}
