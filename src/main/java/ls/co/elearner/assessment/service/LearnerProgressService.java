package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerProgressResponse;
import ls.co.elearner.auth.security.AuthenticatedUser;

public interface LearnerProgressService {

    LearnerProgressResponse getProgress(AuthenticatedUser caller, Long accountId, Long learnerId, Long subjectId);
}
