package ls.co.elearner.assessment.controller;

import jakarta.validation.Valid;
import ls.co.elearner.assessment.dto.AssessmentRequest;
import ls.co.elearner.assessment.dto.AssessmentResponse;
import ls.co.elearner.assessment.dto.LearnerOverviewRow;
import ls.co.elearner.assessment.dto.MarkSheetResponse;
import ls.co.elearner.assessment.dto.PerformanceResponse;
import ls.co.elearner.assessment.dto.SaveMarksRequest;
import ls.co.elearner.assessment.dto.TeacherLearnerRow;
import ls.co.elearner.assessment.service.AssessmentService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers/{profileId}/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @GetMapping("/groups/{groupId}")
    public List<AssessmentResponse> listAssessments(@PathVariable Long profileId, @PathVariable Long groupId,
                                                     @RequestParam(required = false) Long subjectId) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.listAssessments(profileId, groupId, subjectId, caller);
    }

    @PostMapping("/groups/{groupId}")
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentResponse createAssessment(@PathVariable Long profileId, @PathVariable Long groupId,
                                                @Valid @RequestBody AssessmentRequest request) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.createAssessment(profileId, groupId, request, caller);
    }

    @PutMapping("/{id}")
    public AssessmentResponse updateAssessment(@PathVariable Long profileId, @PathVariable Long id,
                                                @Valid @RequestBody AssessmentRequest request) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.updateAssessment(profileId, id, request, caller);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAssessment(@PathVariable Long profileId, @PathVariable Long id) {
        AuthenticatedUser caller = AuthContext.get();
        assessmentService.deleteAssessment(profileId, id, caller);
    }

    @GetMapping("/{id}/marks")
    public MarkSheetResponse getMarks(@PathVariable Long profileId, @PathVariable Long id) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.getMarks(profileId, id, caller);
    }

    @PutMapping("/{id}/marks")
    public AssessmentResponse saveMarks(@PathVariable Long profileId, @PathVariable Long id,
                                         @Valid @RequestBody SaveMarksRequest request) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.saveMarks(profileId, id, request, caller);
    }

    @GetMapping("/groups/{groupId}/performance")
    public PerformanceResponse getPerformance(@PathVariable Long profileId, @PathVariable Long groupId,
                                               @RequestParam Long subjectId) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.getPerformance(profileId, groupId, subjectId, caller);
    }

    @GetMapping("/overview")
    public List<LearnerOverviewRow> getOverview(@PathVariable Long profileId) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.getOverview(profileId, caller);
    }

    @GetMapping("/learners")
    public List<TeacherLearnerRow> getTeacherLearners(@PathVariable Long profileId) {
        AuthenticatedUser caller = AuthContext.get();
        return assessmentService.getTeacherLearners(profileId, caller);
    }
}
