package ls.co.elearner.feedback.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.feedback.dto.AcademicReportRequest;
import ls.co.elearner.feedback.dto.AcademicReportResponse;
import ls.co.elearner.feedback.entity.AcademicReport;
import ls.co.elearner.feedback.service.AcademicReportPdfService;
import ls.co.elearner.feedback.service.AcademicReportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AcademicReportController {

    private final AcademicReportService reportService;
    private final AcademicReportPdfService pdfService;

    @GetMapping("/api/learners/{learnerId}/reports")
    public List<AcademicReportResponse> list(@PathVariable Long learnerId) {
        return reportService.list(AuthContext.get(), learnerId);
    }

    @PostMapping("/api/learners/{learnerId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicReportResponse create(@PathVariable Long learnerId, @Valid @RequestBody AcademicReportRequest request) {
        return reportService.create(AuthContext.get(), learnerId, request);
    }

    @GetMapping("/api/academic-reports/{reportId}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long reportId) {
        AcademicReport report = reportService.loadForView(AuthContext.get(), reportId);
        String learnerName = (report.getLearner().getProfile().getFirstName() + " "
                + report.getLearner().getProfile().getLastName()).trim();
        byte[] bytes = pdfService.render(report, learnerName);
        String filename = "report-" + report.getReportType().name().toLowerCase() + "-" + report.getId() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(filename).build().toString())
                .body(bytes);
    }
}
