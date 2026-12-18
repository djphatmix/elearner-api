package ls.co.elearner.feedback.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.feedback.dto.FeedbackAiDraftResponse;

public interface FeedbackAiAssistService {

    FeedbackAiDraftResponse generateDraft(AuthenticatedUser user, Long learnerId, Long subjectId, FeedbackReportType reportType);
}
