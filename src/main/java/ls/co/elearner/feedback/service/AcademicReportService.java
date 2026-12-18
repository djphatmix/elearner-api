package ls.co.elearner.feedback.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.feedback.dto.AcademicReportRequest;
import ls.co.elearner.feedback.dto.AcademicReportResponse;
import ls.co.elearner.feedback.entity.AcademicReport;

import java.util.List;

public interface AcademicReportService {

    List<AcademicReportResponse> list(AuthenticatedUser user, Long learnerId);

    AcademicReportResponse create(AuthenticatedUser user, Long learnerId, AcademicReportRequest request);

    /** Loads the report for PDF rendering, enforcing the same view permissions as {@link #list}. */
    AcademicReport loadForView(AuthenticatedUser user, Long reportId);
}
