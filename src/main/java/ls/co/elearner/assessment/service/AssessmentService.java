package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.AssessmentRequest;
import ls.co.elearner.assessment.dto.AssessmentResponse;
import ls.co.elearner.assessment.dto.LearnerOverviewRow;
import ls.co.elearner.assessment.dto.TeacherLearnerRow;
import ls.co.elearner.assessment.dto.MarkSheetResponse;
import ls.co.elearner.assessment.dto.PerformanceResponse;
import ls.co.elearner.assessment.dto.SaveMarksRequest;
import ls.co.elearner.auth.security.AuthenticatedUser;

import java.time.LocalDate;
import java.util.List;

public interface AssessmentService {

    List<AssessmentResponse> listAssessments(Long profileId, Long groupId, Long subjectId, AuthenticatedUser caller);

    AssessmentResponse createAssessment(Long profileId, Long groupId, AssessmentRequest request, AuthenticatedUser caller);

    AssessmentResponse updateAssessment(Long profileId, Long id, AssessmentRequest request, AuthenticatedUser caller);

    void deleteAssessment(Long profileId, Long id, AuthenticatedUser caller);

    MarkSheetResponse getMarks(Long profileId, Long id, AuthenticatedUser caller);

    AssessmentResponse saveMarks(Long profileId, Long id, SaveMarksRequest request, AuthenticatedUser caller);

    PerformanceResponse getPerformance(Long profileId, Long groupId, Long subjectId, AuthenticatedUser caller);

    PerformanceResponse getTermPerformance(Long profileId, Long groupId, Long subjectId,
                                           LocalDate from, LocalDate to, AuthenticatedUser caller);

    List<LearnerOverviewRow> getOverview(Long profileId, AuthenticatedUser caller);

    List<TeacherLearnerRow> getTeacherLearners(Long profileId, AuthenticatedUser caller);
}
