package ls.co.elearner.quiz.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.quiz.dto.AttemptProgressRequest;
import ls.co.elearner.quiz.dto.AttemptStartResponse;
import ls.co.elearner.quiz.dto.PractiseQuizRowResponse;
import ls.co.elearner.quiz.dto.PractiseQuizSetupRequest;
import ls.co.elearner.quiz.dto.PractiseSubjectResponse;
import ls.co.elearner.quiz.service.PractiseQuizService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/learners/{learnerId}/practise-quizzes")
public class LearnerPractiseQuizController {

    private final PractiseQuizService practiseQuizService;
    private final LearnerService learnerService;

    public LearnerPractiseQuizController(PractiseQuizService practiseQuizService, LearnerService learnerService) {
        this.practiseQuizService = practiseQuizService;
        this.learnerService = learnerService;
    }

    @GetMapping("/subjects")
    public List<PractiseSubjectResponse> listSubjects(@PathVariable Long learnerId) {
        return practiseQuizService.listSubjects(ownProfileId(learnerId));
    }

    @GetMapping("/topics")
    public List<String> listTopics(@PathVariable Long learnerId, @RequestParam Long subjectId) {
        return practiseQuizService.listTopics(ownProfileId(learnerId), subjectId);
    }

    @PostMapping
    public AttemptStartResponse generate(@PathVariable Long learnerId,
                                         @Valid @RequestBody PractiseQuizSetupRequest request) {
        return practiseQuizService.generate(ownProfileId(learnerId), request);
    }

    @GetMapping
    public List<PractiseQuizRowResponse> listMine(@PathVariable Long learnerId) {
        return practiseQuizService.listMine(ownProfileId(learnerId));
    }

    @GetMapping("/{practiseQuizId}")
    public Object getAttempt(@PathVariable Long learnerId, @PathVariable Long practiseQuizId) {
        return practiseQuizService.getAttempt(ownProfileId(learnerId), practiseQuizId);
    }

    @PutMapping("/{practiseQuizId}")
    public void saveProgress(@PathVariable Long learnerId, @PathVariable Long practiseQuizId,
                             @Valid @RequestBody AttemptProgressRequest progress) {
        practiseQuizService.saveProgress(ownProfileId(learnerId), practiseQuizId, progress);
    }

    @PostMapping("/{practiseQuizId}/submit")
    public Object submit(@PathVariable Long learnerId, @PathVariable Long practiseQuizId,
                         @Valid @RequestBody AttemptProgressRequest progress) {
        return practiseQuizService.submit(ownProfileId(learnerId), practiseQuizId, progress);
    }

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
