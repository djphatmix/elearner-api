package ls.co.elearner.feedback.service;

import lombok.RequiredArgsConstructor;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.feedback.dto.AcademicReportRequest;
import ls.co.elearner.feedback.dto.AcademicReportResponse;
import ls.co.elearner.feedback.entity.AcademicReport;
import ls.co.elearner.feedback.repository.AcademicReportRepository;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.parentlearner.repository.ParentLearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AcademicReportServiceImpl implements AcademicReportService {

    private final AcademicReportRepository reportRepository;
    private final LearnerRepository learnerRepository;
    private final SubjectRepository subjectRepository;
    private final ProfileRepository profileRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final ParentLearnerRepository parentLearnerRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AcademicReportResponse> list(AuthenticatedUser user, Long learnerId) {
        Learner learner = loadLearner(learnerId);
        assertCanView(user, learner);
        return reportRepository.findByLearnerIdOrderByCreatedAtDesc(learnerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public AcademicReportResponse create(AuthenticatedUser user, Long learnerId, AcademicReportRequest request) {
        Learner learner = loadLearner(learnerId);
        assertCanWrite(user, learner);
        Long accountId = learner.getProfile().getAccount().getId();
        Subject subject = subjectRepository.findByIdAndAccountId(request.subjectId(), accountId)
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        Profile author = profileRepository.findById(user.profileId())
                .orElseThrow(() -> new ApiException("Author profile not found", HttpStatus.UNAUTHORIZED));

        AcademicReport report = new AcademicReport();
        report.setLearner(learner);
        report.setSubject(subject);
        report.setAuthorProfile(author);
        report.setReportType(request.reportType());
        report.setContent(request.content().trim());
        return toResponse(reportRepository.save(report));
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicReport loadForView(AuthenticatedUser user, Long reportId) {
        AcademicReport report = reportRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new ApiException("Report not found", HttpStatus.NOT_FOUND));
        assertCanView(user, report.getLearner());
        return report;
    }

    private Learner loadLearner(Long learnerId) {
        return learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
    }

    private void assertCanView(AuthenticatedUser user, Learner learner) {
        switch (user.role()) {
            case SUPER_ADMIN, ADMIN -> { }
            case TEACHER -> assertTeacherTeachesLearner(user, learner);
            case PARENT -> {
                if (parentLearnerRepository.findByProfileIdAndLearnerId(user.profileId(), learner.getId()).isEmpty()) {
                    throw new ApiException("You can only view reports for your own children", HttpStatus.FORBIDDEN);
                }
            }
            default -> throw new ApiException("You cannot view academic reports", HttpStatus.FORBIDDEN);
        }
    }

    private void assertCanWrite(AuthenticatedUser user, Learner learner) {
        if (user.role() == Role.TEACHER) {
            assertTeacherTeachesLearner(user, learner);
            return;
        }
        throw new ApiException("Only teachers can save academic reports", HttpStatus.FORBIDDEN);
    }

    private void assertTeacherTeachesLearner(AuthenticatedUser user, Learner learner) {
        Long groupId = learner.getGroup() == null ? null : learner.getGroup().getId();
        if (groupId == null || !timetableEntryRepository.existsByTeacherProfileIdAndGroupId(user.profileId(), groupId)) {
            throw new ApiException("You can only manage reports for learners in your classes", HttpStatus.FORBIDDEN);
        }
    }

    private AcademicReportResponse toResponse(AcademicReport report) {
        Profile author = report.getAuthorProfile();
        return new AcademicReportResponse(
                report.getId(),
                report.getLearner().getId(),
                report.getSubject().getId(),
                report.getSubject().getName(),
                report.getReportType(),
                report.getContent(),
                (author.getFirstName() + " " + author.getLastName()).trim(),
                report.getCreatedAt());
    }
}
