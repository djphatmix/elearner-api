package ls.co.elearner.feedback.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.feedback.dto.FeedbackPageResponse;
import ls.co.elearner.feedback.dto.FeedbackRequest;
import ls.co.elearner.feedback.dto.FeedbackResponse;

public interface AcademicFeedbackService {

    FeedbackPageResponse list(AuthenticatedUser user, Long learnerId, int page, int size);

    FeedbackResponse create(AuthenticatedUser user, Long learnerId, FeedbackRequest request);

    FeedbackResponse update(AuthenticatedUser user, Long feedbackId, FeedbackRequest request);

    void delete(AuthenticatedUser user, Long feedbackId);
}
