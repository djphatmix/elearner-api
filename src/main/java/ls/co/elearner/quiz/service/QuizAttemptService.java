package ls.co.elearner.quiz.service;

import ls.co.elearner.quiz.dto.AttemptProgressRequest;
import ls.co.elearner.quiz.dto.AttemptStartResponse;
import ls.co.elearner.quiz.dto.MyQuizDetailResponse;
import ls.co.elearner.quiz.dto.MyQuizRowResponse;

import java.util.List;

/**
 * Learners taking a published quiz: one question at a time, with a stopwatch per question that only ever
 * grows. The correct answers and explanations are withheld until the attempt is submitted.
 */
public interface QuizAttemptService {

    /** The quizzes published to the signed-in learner's class, newest first. Nothing, if they have no class. */
    List<MyQuizRowResponse> listMyQuizzes(Long learnerProfileId);

    /** One published quiz with the learner's own history of finished attempts (oldest first). */
    MyQuizDetailResponse getMyQuizDetail(Long learnerProfileId, Long quizId);

    /** Starts the quiz, or continues an unfinished attempt if there is one. A finished quiz starts a retake. */
    AttemptStartResponse startAttempt(Long learnerProfileId, Long quizId);

    /** An unfinished attempt (an {@code AttemptInProgressResponse}) or a finished one (an {@code AttemptResultResponse}). */
    Object getAttempt(Long learnerProfileId, Long attemptId);

    /** Saves where the learner has got to, so they can leave and carry on later. */
    void saveProgress(Long learnerProfileId, Long attemptId, AttemptProgressRequest progress);

    /** Saves the last answers and finishes the attempt, returning the full result. */
    Object submitAttempt(Long learnerProfileId, Long attemptId, AttemptProgressRequest progress);
}
