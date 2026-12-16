package ls.co.elearner.assessment.controller;

import ls.co.elearner.assessment.dto.LearnerProgressResponse;
import ls.co.elearner.assessment.service.LearnerProgressService;
import ls.co.elearner.auth.security.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/learners/{learnerId}/progress")
public class LearnerProgressController {

    private final LearnerProgressService learnerProgressService;

    public LearnerProgressController(LearnerProgressService learnerProgressService) {
        this.learnerProgressService = learnerProgressService;
    }

    @GetMapping
    public LearnerProgressResponse getProgress(@PathVariable Long learnerId,
                                               @RequestParam Long accountId,
                                               @RequestParam(required = false) Long subjectId) {
        return learnerProgressService.getProgress(AuthContext.get(), accountId, learnerId, subjectId);
    }
}
