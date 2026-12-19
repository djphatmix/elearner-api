package ls.co.elearner.assessment.controller;

import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse;
import ls.co.elearner.assessment.service.LearnerAssessmentService;
import ls.co.elearner.auth.security.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/learners/{learnerId}/assessments")
public class LearnerAssessmentController {

    private final LearnerAssessmentService learnerAssessmentService;

    public LearnerAssessmentController(LearnerAssessmentService learnerAssessmentService) {
        this.learnerAssessmentService = learnerAssessmentService;
    }

    @GetMapping
    public LearnerAssessmentsResponse getLearnerAssessments(@PathVariable Long learnerId) {
        return learnerAssessmentService.getLearnerAssessments(AuthContext.get(), learnerId);
    }
}
