package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerProgressResponse;
import ls.co.elearner.assessment.dto.LearnerProgressResponse.ProgressPoint;
import ls.co.elearner.assessment.entity.Assessment;
import ls.co.elearner.assessment.entity.AssessmentKind;
import ls.co.elearner.assessment.entity.AssessmentMark;
import ls.co.elearner.assessment.repository.AssessmentMarkRepository;
import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.repository.TermRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import ls.co.elearner.exception.ApiException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LearnerProgressServiceImpl implements LearnerProgressService {

    // Bucket model mirrors AssessmentServiceImpl's BUCKET_OF/KINDS so the progress trend counts the same
    // assessment kinds that feed the weighted grade/report-card calculation (ASSIGNMENT, TEST, EXAM, QUIZ).
    private static final Set<AssessmentKind> KINDS = Set.of(AssessmentKind.ASSIGNMENT, AssessmentKind.TEST,
            AssessmentKind.EXAM, AssessmentKind.QUIZ);
    private static final BigDecimal QUARTER = new BigDecimal("25");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final LearnerRepository learnerRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentMarkRepository assessmentMarkRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final TermRepository termRepository;

    public LearnerProgressServiceImpl(LearnerRepository learnerRepository,
                                      AssessmentRepository assessmentRepository,
                                      AssessmentMarkRepository assessmentMarkRepository,
                                      TimetableEntryRepository timetableEntryRepository,
                                      TermRepository termRepository) {
        this.learnerRepository = learnerRepository;
        this.assessmentRepository = assessmentRepository;
        this.assessmentMarkRepository = assessmentMarkRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.termRepository = termRepository;
    }

    @Override
    public LearnerProgressResponse getProgress(AuthenticatedUser caller, Long accountId, Long learnerId, Long subjectId) {
        Learner learner = learnerRepository.findById(learnerId)
                .filter(l -> l.getProfile() != null && Objects.equals(l.getProfile().getAccount().getId(), accountId))
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        List<Term> terms = termRepository.findByAccountIdAndYear(accountId, year, Sort.by("startDate"));
        LocalDate from = terms.isEmpty() ? LocalDate.of(year, 1, 1) : terms.get(0).getStartDate();
        LocalDate to = terms.isEmpty() ? LocalDate.of(year, 12, 31) : terms.get(terms.size() - 1).getEndDate().toLocalDate();
        if (learner.getGroup() == null) {
            return new LearnerProgressResponse(from, to, List.of(), subjectId, null, List.of());
        }
        Long groupId = learner.getGroup().getId();
        assertTeacherTeachesGroup(caller, groupId);

        // Bucketing uses the effective date (assignedDate) so backdated assessments land in the right term.
        List<Assessment> classAssessments = assessmentRepository
                .findByAccountIdAndGroupIdAndAssignedDateBetween(accountId, groupId, from, to);
        // Offer every subject taught to the class (not just ones with assessments in the window) so
        // subjects with only attendance records, like English for Tsepo, remain selectable.
        List<Subject> taughtSubjects = timetableEntryRepository
                .findByGroupIdOrderByPeriodStartTimeAsc(groupId).stream()
                .map(te -> te.getSubject())
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.comparing(Subject::getName))
                .toList();
        List<LearnerProgressResponse.SubjectOption> subjectOptions = taughtSubjects.stream()
                .map(s -> new LearnerProgressResponse.SubjectOption(s.getId(), s.getName()))
                .toList();
        Subject subject = resolveSubject(taughtSubjects, classAssessments, subjectId);
        if (subject == null) {
            return new LearnerProgressResponse(from, today, subjectOptions, subjectId, null, List.of());
        }
        List<Assessment> subjectAssessments = classAssessments.stream()
                .filter(a -> Objects.equals(a.getSubject().getId(), subject.getId()))
                .toList();

        Map<Long, List<AssessmentMark>> marksByAssessment = loadMarks(subjectAssessments);

        List<ProgressPoint> points = new ArrayList<>();
        for (Term term : terms) {
            LocalDate termStart = term.getStartDate();
            LocalDate termEnd = term.getEndDate().toLocalDate();
            points.add(buildPoint(learnerId, subjectAssessments, marksByAssessment,
                    term.getName(), termStart, termEnd));
        }
        return new LearnerProgressResponse(from, to, subjectOptions, subject.getId(), subject.getName(), points);
    }

    private ProgressPoint buildPoint(Long learnerId, List<Assessment> assessments,
                                     Map<Long, List<AssessmentMark>> marksByAssessment,
                                     String termName, LocalDate termStart, LocalDate termEnd) {
        List<Assessment> inWindow = assessments.stream()
                .filter(a -> !a.getAssignedDate().isBefore(termStart) && !a.getAssignedDate().isAfter(termEnd))
                .toList();

        Map<Long, BigDecimal> learnerAverages = new HashMap<>();
        Map<Long, List<Long>> learnerIds = new HashMap<>();
        for (Assessment a : inWindow) {
            for (AssessmentMark m : marksByAssessment.getOrDefault(a.getId(), List.of())) {
                learnerIds.computeIfAbsent(m.getLearner().getId(), k -> new ArrayList<>()).add(a.getId());
            }
        }
        for (Long id : learnerIds.keySet()) {
            BigDecimal avg = averageFor(id, inWindow, marksByAssessment);
            if (avg != null) {
                learnerAverages.put(id, avg);
            }
        }

        BigDecimal learnerAverage = learnerAverages.get(learnerId);
        BigDecimal classAverage = learnerAverages.isEmpty() ? null : mean(learnerAverages.values());
        Integer position = null;
        if (learnerAverage != null) {
            position = denseRank(learnerAverages, learnerId);
        }
        int classSize = (int) learnerAverages.size();
        return new ProgressPoint(termName, termStart, termEnd, scale(learnerAverage), scale(classAverage), position, classSize);
    }

    private BigDecimal averageFor(Long learnerId, List<Assessment> assessments,
                                  Map<Long, List<AssessmentMark>> marksByAssessment) {
        Map<AssessmentKind, List<BigDecimal>> percents = new EnumMap<>(AssessmentKind.class);
        for (AssessmentKind kind : KINDS) {
            List<BigDecimal> results = new ArrayList<>();
            for (Assessment a : assessments) {
                if (bucketOf(a.getKind()) != kind) {
                    continue;
                }
                marksByAssessment.getOrDefault(a.getId(), List.of()).stream()
                        .filter(m -> m.getLearner().getId().equals(learnerId))
                        .findFirst()
                        .ifPresent(m -> results.add(m.getScore().multiply(HUNDRED)
                                .divide(a.getMaxScore(), 4, RoundingMode.HALF_UP)));
            }
            if (!results.isEmpty()) {
                percents.put(kind, List.of(mean(results)));
            }
        }
        if (percents.isEmpty()) {
            return null;
        }
        BigDecimal weightedSum = BigDecimal.ZERO;
        BigDecimal weightTotal = BigDecimal.ZERO;
        for (Map.Entry<AssessmentKind, List<BigDecimal>> e : percents.entrySet()) {
            weightedSum = weightedSum.add(e.getValue().get(0).multiply(QUARTER));
            weightTotal = weightTotal.add(QUARTER);
        }
        return weightedSum.divide(weightTotal, 4, RoundingMode.HALF_UP);
    }

    private static AssessmentKind bucketOf(AssessmentKind kind) {
        return switch (kind) {
            case CLASSWORK, HOMEWORK, GROUP_WORK -> AssessmentKind.ASSIGNMENT;
            case MOCK_EXAM, PRACTICE_TEST -> AssessmentKind.TEST;
            default -> kind;
        };
    }

    private static Integer denseRank(Map<Long, BigDecimal> averages, Long learnerId) {
        List<BigDecimal> distinct = averages.values().stream()
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
        return distinct.indexOf(averages.get(learnerId)) + 1;
    }

    private static BigDecimal mean(java.util.Collection<BigDecimal> values) {
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }

    private static Subject resolveSubject(List<Subject> taughtSubjects, List<Assessment> assessments, Long subjectId) {
        if (subjectId != null) {
            return taughtSubjects.stream().filter(s -> s.getId().equals(subjectId)).findFirst().orElse(null);
        }
        // Default to the first subject (alphabetically) that has assessments, so the trend chart still
        // shows data out of the box; fall back to the first taught subject if none has assessments.
        List<Subject> assessedSubjects = assessments.stream()
                .map(Assessment::getSubject)
                .distinct()
                .sorted(Comparator.comparing(Subject::getName))
                .collect(Collectors.toList());
        if (!assessedSubjects.isEmpty()) {
            return assessedSubjects.get(0);
        }
        return taughtSubjects.isEmpty() ? null : taughtSubjects.get(0);
    }

    private void assertTeacherTeachesGroup(AuthenticatedUser caller, Long groupId) {
        if (caller == null || caller.role() != Role.TEACHER) {
            return;
        }
        // A teacher's classes come from their timetable lessons: see TeacherServiceImpl.getOwnClassAssignments.
        boolean teachesClass = timetableEntryRepository.existsByTeacherProfileIdAndGroupId(caller.profileId(), groupId);
        if (!teachesClass) {
            throw new ApiException("You can only view progress for classes you teach", HttpStatus.FORBIDDEN);
        }
    }

    private Map<Long, List<AssessmentMark>> loadMarks(List<Assessment> assessments) {
        if (assessments.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = assessments.stream().map(Assessment::getId).toList();
        return assessmentMarkRepository.findByAssessmentIdIn(ids).stream()
                .collect(Collectors.groupingBy(m -> m.getAssessment().getId()));
    }
}
