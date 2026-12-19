package ls.co.elearner.quiz.service;

import ls.co.elearner.quiz.dto.MyQuizRowResponse;
import ls.co.elearner.quiz.entity.Quiz;
import ls.co.elearner.quiz.entity.QuizAttempt;

import java.util.List;

/** One learner's progress through one quiz, worked out from their attempts. */
public record QuizAttemptState(
        String status,
        Long openAttemptId,
        int completedCount,
        MyQuizRowResponse.Latest latest,
        Integer bestPercent) {

    /** The attempts must be ordered oldest first. */
    public static QuizAttemptState of(Quiz quiz, List<QuizAttempt> ascendingAttempts) {
        QuizAttempt open = ascendingAttempts.stream().filter(a -> a.getCompletedAt() == null).findFirst().orElse(null);
        List<QuizAttempt> done = ascendingAttempts.stream().filter(a -> a.getCompletedAt() != null).toList();
        QuizAttempt lastDone = done.isEmpty() ? null : done.get(done.size() - 1);
        QuizServiceImpl.Score lastScore = lastDone == null ? null : QuizServiceImpl.scoreAttempt(quiz, lastDone);
        String status = open != null ? "IN_PROGRESS" : !done.isEmpty() ? "DONE" : "NEW";
        MyQuizRowResponse.Latest latest = lastDone == null || lastScore == null ? null
                : new MyQuizRowResponse.Latest(lastDone.getId(), lastScore.correct(), lastScore.total(), lastScore.percent(),
                        lastDone.getCompletedAt().toString());
        Integer bestPercent = done.isEmpty() ? null
                : done.stream().mapToInt(a -> QuizServiceImpl.scoreAttempt(quiz, a).percent()).max().orElse(0);
        return new QuizAttemptState(status, open == null ? null : open.getId(), done.size(), latest, bestPercent);
    }
}
