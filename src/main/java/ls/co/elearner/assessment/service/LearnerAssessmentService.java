package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse;
import ls.co.elearner.assessment.dto.LearnerDashboardResponse;
import ls.co.elearner.auth.security.AuthenticatedUser;

public interface LearnerAssessmentService {

    LearnerAssessmentsResponse getLearnerAssessments(AuthenticatedUser caller, Long learnerId);

    LearnerDashboardResponse getLearnerDashboard(AuthenticatedUser caller, Long learnerId);
}
