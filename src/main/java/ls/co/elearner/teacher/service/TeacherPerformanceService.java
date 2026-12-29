package ls.co.elearner.teacher.service;

import ls.co.elearner.assessment.entity.Assessment;
import ls.co.elearner.assessment.entity.AssessmentMark;
import ls.co.elearner.assessment.repository.AssessmentMarkRepository;
import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.teacher.dto.TeacherPerformanceResponse;
import ls.co.elearner.teacher.dto.TeacherPerformanceResponse.ClassPerformance;
import ls.co.elearner.teacher.dto.TeacherPerformanceResponse.TermPerformance;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.model.TeacherClass;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.repository.TermRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TeacherPerformanceService {

    private static final BigDecimal PASS_PERCENT = new BigDecimal("50");
    private static final int SCALE = 1;

    private final TeacherService teacherService;
    private final TermRepository termRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentMarkRepository assessmentMarkRepository;

    public TeacherPerformanceService(TeacherService teacherService,
                                     TermRepository termRepository,
                                     AssessmentRepository assessmentRepository,
                                     AssessmentMarkRepository assessmentMarkRepository) {
        this.teacherService = teacherService;
        this.termRepository = termRepository;
        this.assessmentRepository = assessmentRepository;
        this.assessmentMarkRepository = assessmentMarkRepository;
    }

    @Transactional(readOnly = true)
    public TeacherPerformanceResponse getPerformance(Long teacherId, AuthenticatedUser caller) {
        if (caller.role() != Role.SUPER_ADMIN && caller.role() != Role.ADMIN) {
            throw new ApiException("Only admins can view teacher performance", HttpStatus.FORBIDDEN);
        }
        Teacher teacher = teacherService.getTeacher(teacherId);
        Long accountId = teacher.getProfile().getAccount().getId();
        List<Term> terms = termRepository.findByAccountId(accountId, Sort.by("startDate"));

        List<ClassPerformance> classes = new ArrayList<>();
        for (TeacherClass assignment : teacherService.getClassesForTeacher(teacherId)) {
            Long groupId = assignment.group().getId();
            Long subjectId = assignment.subject().getId();
            List<Assessment> assessments =
                    assessmentRepository.findByAccountIdAndGroupIdAndSubjectId(accountId, groupId, subjectId);

            List<TermPerformance> termStats = new ArrayList<>();
            for (Term term : terms) {
                TermPerformance stats = buildTermPerformance(term, assessments);
                if (stats != null) {
                    termStats.add(stats);
                }
            }
            classes.add(new ClassPerformance(
                    groupId,
                    assignment.group().getName(),
                    subjectId,
                    assignment.subject().getName(),
                    termStats));
        }
        return new TeacherPerformanceResponse(teacherId, classes);
    }

    private TermPerformance buildTermPerformance(Term term, List<Assessment> assessments) {
        LocalDate from = term.getStartDate();
        LocalDate to = term.getEndDate().toLocalDate();
        List<Assessment> termAssessments = assessments.stream()
                .filter(a -> !a.getDueDate().isBefore(from) && !a.getDueDate().isAfter(to))
                .toList();
        if (termAssessments.isEmpty()) {
            return null;
        }

        Map<Long, Assessment> assessmentsById = termAssessments.stream()
                .collect(Collectors.toMap(Assessment::getId, a -> a));
        List<AssessmentMark> marks = assessmentMarkRepository.findByAssessmentIdIn(
                new ArrayList<>(assessmentsById.keySet()));
        if (marks.isEmpty()) {
            return null;
        }

        // Each learner's overall term mark is their total score over total possible score.
        Map<Long, BigDecimal[]> totalsByLearner = new HashMap<>();
        List<BigDecimal> individualPercents = new ArrayList<>();
        for (AssessmentMark mark : marks) {
            Assessment assessment = assessmentsById.get(mark.getAssessment().getId());
            BigDecimal max = assessment.getMaxScore();
            if (max == null || max.signum() <= 0) {
                continue;
            }
            individualPercents.add(percent(mark.getScore(), max));
            BigDecimal[] totals = totalsByLearner.computeIfAbsent(
                    mark.getLearner().getId(), id -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            totals[0] = totals[0].add(mark.getScore());
            totals[1] = totals[1].add(max);
        }
        if (totalsByLearner.isEmpty()) {
            return null;
        }

        List<BigDecimal> learnerAverages = totalsByLearner.values().stream()
                .map(t -> percent(t[0], t[1]))
                .sorted()
                .toList();
        int passed = (int) learnerAverages.stream().filter(p -> p.compareTo(PASS_PERCENT) >= 0).count();
        int learnerCount = learnerAverages.size();

        return new TermPerformance(
                term.getId(),
                term.getName(),
                term.getYear(),
                learnerCount,
                passed,
                learnerCount - passed,
                mean(learnerAverages),
                median(learnerAverages),
                individualPercents.stream().max(Comparator.naturalOrder()).orElse(null),
                individualPercents.stream().min(Comparator.naturalOrder()).orElse(null),
                // Highest/lowest overall are learner term averages, not single-assessment marks.
                learnerAverages.get(learnerCount - 1),
                learnerAverages.get(0));
    }

    private static BigDecimal percent(BigDecimal score, BigDecimal max) {
        return score.multiply(BigDecimal.valueOf(100)).divide(max, SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal mean(List<BigDecimal> sorted) {
        BigDecimal sum = sorted.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(sorted.size()), SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal median(List<BigDecimal> sorted) {
        int n = sorted.size();
        if (n % 2 == 1) {
            return sorted.get(n / 2);
        }
        return sorted.get(n / 2 - 1).add(sorted.get(n / 2))
                .divide(BigDecimal.valueOf(2), SCALE, RoundingMode.HALF_UP);
    }
}
