package ls.co.elearner.quiz.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.quiz.dto.AttemptProgressRequest;
import ls.co.elearner.quiz.dto.AttemptStartResponse;
import ls.co.elearner.quiz.dto.MyQuizDetailResponse;
import ls.co.elearner.quiz.dto.MyQuizRowResponse;
import ls.co.elearner.quiz.service.QuizAttemptService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The learner's own quizzes: published to their class, taken one question at a time. */
@RestController
@RequestMapping("/api/learners/{learnerId}")
public class LearnerQuizController {

    private final QuizAttemptService quizAttemptService;
    private final LearnerService learnerService;

    public LearnerQuizController(QuizAttemptService quizAttemptService, LearnerService learnerService) {
        this.quizAttemptService = quizAttemptService;
        this.learnerService = learnerService;
    }

    @GetMapping("/quizzes")
    public List<MyQuizRowResponse> listMyQuizzes(@PathVariable Long learnerId) {
        return quizAttemptService.listMyQuizzes(ownProfileId(learnerId));
    }

    @GetMapping("/quizzes/{quizId}")
    public MyQuizDetailResponse getMyQuizDetail(@PathVariable Long learnerId, @PathVariable Long quizId) {
        return quizAttemptService.getMyQuizDetail(ownProfileId(learnerId), quizId);
    }

    @PostMapping("/quizzes/{quizId}/attempts")
    public AttemptStartResponse startAttempt(@PathVariable Long learnerId, @PathVariable Long quizId) {
        return quizAttemptService.startAttempt(ownProfileId(learnerId), quizId);
    }

    @GetMapping("/quiz-attempts/{attemptId}")
    public Object getAttempt(@PathVariable Long learnerId, @PathVariable Long attemptId) {
        return quizAttemptService.getAttempt(ownProfileId(learnerId), attemptId);
    }

    @PutMapping("/quiz-attempts/{attemptId}")
    public void saveProgress(@PathVariable Long learnerId, @PathVariable Long attemptId,
                             @Valid @RequestBody AttemptProgressRequest progress) {
        quizAttemptService.saveProgress(ownProfileId(learnerId), attemptId, progress);
    }

    @PostMapping("/quiz-attempts/{attemptId}/submit")
    public Object submitAttempt(@PathVariable Long learnerId, @PathVariable Long attemptId,
                                @Valid @RequestBody AttemptProgressRequest progress) {
        return quizAttemptService.submitAttempt(ownProfileId(learnerId), attemptId, progress);
    }

    /** Returns the caller's profile id only when the path learner belongs to the caller. */
    private Long ownProfileId(Long learnerId) {
        var user = AuthContext.get();
        if (user == null) {
            throw new ApiException("Not authenticated", HttpStatus.UNAUTHORIZED);
        }
        Long learnerProfileId = learnerService.getLearner(learnerId).getProfile().getId();
        if (!learnerProfileId.equals(user.profileId())) {
            throw new ApiException("You can only access your own quizzes", HttpStatus.FORBIDDEN);
        }
        return user.profileId();
    }
}
