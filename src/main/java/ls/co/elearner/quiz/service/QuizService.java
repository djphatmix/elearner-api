package ls.co.elearner.quiz.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.quiz.dto.GenerateQuizRequest;
import ls.co.elearner.quiz.dto.GenerateQuizResponse;
import ls.co.elearner.quiz.dto.PublishQuizRequest;
import ls.co.elearner.quiz.dto.QuizResultsResponse;
import ls.co.elearner.quiz.dto.QuizRowResponse;
import ls.co.elearner.quiz.dto.QuizScopeResponse;
import ls.co.elearner.quiz.dto.SaveQuizRequest;
import ls.co.elearner.quiz.dto.UpdateQuizRequest;

import java.util.List;

/**
 * Quiz Setup, the teacher's side: a quiz belongs to a grade (every class of it), a subject and a topic. Every
 * teacher who teaches that subject in that grade can see it, edit its questions and publish it; only the
 * teacher who saved it may delete it.
 */
public interface QuizService {

    /** The grade and subject pairs the signed-in teacher teaches, in at least one class of the grade. */
    List<QuizScopeResponse> listScopes(Long profileId, AuthenticatedUser caller);

    /** The topics with knowledge-base content for this grade and subject, one spelling each, sorted. */
    List<String> listTopics(Long profileId, AuthenticatedUser caller, Long gradeId, Long subjectId);

    /** Quizzes of every grade and subject the teacher teaches, newest first, whoever saved them. */
    List<QuizRowResponse> listQuizzes(Long profileId, AuthenticatedUser caller);

    /** One quiz, for the page where its questions are edited. */
    QuizRowResponse getQuiz(Long profileId, AuthenticatedUser caller, Long quizId);

    /** Asks the AI to draft questions from what was ingested for this grade, subject and (optionally) topic. */
    GenerateQuizResponse generateQuestions(Long profileId, AuthenticatedUser caller, GenerateQuizRequest request);

    /** Saves an approved quiz for a grade, subject and topic the teacher teaches. */
    QuizRowResponse saveQuiz(Long profileId, AuthenticatedUser caller, SaveQuizRequest request);

    /** Replaces the quiz's questions. Attempts already in progress keep their own copy of the old questions. */
    QuizRowResponse updateQuiz(Long profileId, AuthenticatedUser caller, Long quizId, UpdateQuizRequest request);

    /** Only the teacher who saved a quiz can delete it; its publication and learners' attempts go with it. */
    void deleteQuiz(Long profileId, AuthenticatedUser caller, Long quizId);

    /** Sends (or re-sends) the quiz to the chosen classes of its own grade. */
    QuizRowResponse publishQuiz(Long profileId, AuthenticatedUser caller, Long quizId, PublishQuizRequest request);

    /** Takes the quiz back from learners. Attempts already made are kept for the results. */
    QuizRowResponse unpublishQuiz(Long profileId, AuthenticatedUser caller, Long quizId);

    /** How the learners did, each from their latest finished attempt. */
    QuizResultsResponse getResults(Long profileId, AuthenticatedUser caller, Long quizId);
}
