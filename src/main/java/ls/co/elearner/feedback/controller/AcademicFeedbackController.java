package ls.co.elearner.feedback.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.feedback.dto.FeedbackAiDraftResponse;
import ls.co.elearner.feedback.dto.FeedbackPageResponse;
import ls.co.elearner.feedback.dto.FeedbackRequest;
import ls.co.elearner.feedback.dto.FeedbackResponse;
import ls.co.elearner.feedback.service.AcademicFeedbackService;
import ls.co.elearner.feedback.service.FeedbackReportType;
import ls.co.elearner.feedback.service.FeedbackAiAssistService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AcademicFeedbackController {

    private final AcademicFeedbackService feedbackService;
    private final FeedbackAiAssistService aiAssistService;

    @GetMapping("/api/learners/{learnerId}/feedback/ai-assist")
    public FeedbackAiDraftResponse aiAssist(@PathVariable Long learnerId,
                                            @RequestParam Long subjectId,
                                            @RequestParam FeedbackReportType reportType) {
        return aiAssistService.generateDraft(AuthContext.get(), learnerId, subjectId, reportType);
    }

    @GetMapping("/api/learners/{learnerId}/feedback")
    public FeedbackPageResponse list(@PathVariable Long learnerId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return feedbackService.list(AuthContext.get(), learnerId, page, size);
    }

    @PostMapping("/api/learners/{learnerId}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackResponse create(@PathVariable Long learnerId, @Valid @RequestBody FeedbackRequest request) {
        return feedbackService.create(AuthContext.get(), learnerId, request);
    }

    @PutMapping("/api/feedback/{feedbackId}")
    public FeedbackResponse update(@PathVariable Long feedbackId, @Valid @RequestBody FeedbackRequest request) {
        return feedbackService.update(AuthContext.get(), feedbackId, request);
    }

    @DeleteMapping("/api/feedback/{feedbackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long feedbackId) {
        feedbackService.delete(AuthContext.get(), feedbackId);
    }
}
