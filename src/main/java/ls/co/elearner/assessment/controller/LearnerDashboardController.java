package ls.co.elearner.assessment.controller;

import ls.co.elearner.assessment.dto.LearnerDashboardResponse;
import ls.co.elearner.assessment.service.LearnerAssessmentService;
import ls.co.elearner.auth.security.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/learners/{learnerId}/dashboard")
public class LearnerDashboardController {

    private final LearnerAssessmentService learnerAssessmentService;

    public LearnerDashboardController(LearnerAssessmentService learnerAssessmentService) {
        this.learnerAssessmentService = learnerAssessmentService;
    }

    @GetMapping
    public LearnerDashboardResponse getLearnerDashboard(@PathVariable Long learnerId) {
        return learnerAssessmentService.getLearnerDashboard(AuthContext.get(), learnerId);
    }
}
