package ls.co.elearner.quiz.dto;

import java.util.List;

/** An unfinished attempt: the questions without answers, and where the learner has got to. */
public record AttemptInProgressResponse(
        String state,
        Long attemptId,
        Long quizId,
        String gradeName,
        String subjectName,
        String topic,
        String startedAt,
        List<LearnerQuestionData> questions,
        int currentIndex,
        List<Integer> answers,
        List<Long> durationsMs) {
}
