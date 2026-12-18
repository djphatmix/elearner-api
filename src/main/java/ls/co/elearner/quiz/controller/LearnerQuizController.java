package ls.co.elearner.quiz.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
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
@RequestMapping("/api/learners/me")
public class LearnerQuizController {

    private final QuizAttemptService quizAttemptService;

    public LearnerQuizController(QuizAttemptService quizAttemptService) {
        this.quizAttemptService = quizAttemptService;
    }

    @GetMapping("/quizzes")
    public List<MyQuizRowResponse> listMyQuizzes() {
        return quizAttemptService.listMyQuizzes(currentProfileId());
    }

    @GetMapping("/quizzes/{quizId}")
    public MyQuizDetailResponse getMyQuizDetail(@PathVariable Long quizId) {
        return quizAttemptService.getMyQuizDetail(currentProfileId(), quizId);
    }

    @PostMapping("/quizzes/{quizId}/attempts")
    public AttemptStartResponse startAttempt(@PathVariable Long quizId) {
        return quizAttemptService.startAttempt(currentProfileId(), quizId);
    }

    @GetMapping("/quiz-attempts/{attemptId}")
    public Object getAttempt(@PathVariable Long attemptId) {
        return quizAttemptService.getAttempt(currentProfileId(), attemptId);
    }

    @PutMapping("/quiz-attempts/{attemptId}")
    public void saveProgress(@PathVariable Long attemptId, @Valid @RequestBody AttemptProgressRequest progress) {
        quizAttemptService.saveProgress(currentProfileId(), attemptId, progress);
    }

    @PostMapping("/quiz-attempts/{attemptId}/submit")
    public Object submitAttempt(@PathVariable Long attemptId, @Valid @RequestBody AttemptProgressRequest progress) {
        return quizAttemptService.submitAttempt(currentProfileId(), attemptId, progress);
    }

    private Long currentProfileId() {
        var user = AuthContext.get();
        if (user == null) {
            throw new ApiException("Not authenticated", HttpStatus.UNAUTHORIZED);
        }
        return user.profileId();
    }
}
