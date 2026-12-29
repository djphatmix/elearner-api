package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse;
import ls.co.elearner.assessment.dto.LearnerDashboardResponse;
import ls.co.elearner.assessment.dto.LearnerDashboardResponse.DueAssignmentDto;
import ls.co.elearner.assessment.dto.LearnerDashboardResponse.UpcomingWorkDto;
import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse.AssessmentItemDto;
import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse.AssessmentMarkDto;
import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse.SubjectSummaryDto;
import ls.co.elearner.assessment.entity.Assessment;
import ls.co.elearner.assessment.entity.AssessmentKind;
import ls.co.elearner.assessment.entity.AssessmentMark;
import ls.co.elearner.assessment.repository.AssessmentMarkRepository;
import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.quiz.dto.MyQuizRowResponse;
import ls.co.elearner.quiz.entity.PractiseQuiz;
import ls.co.elearner.quiz.entity.Quiz;
import ls.co.elearner.quiz.entity.QuizAttempt;
import ls.co.elearner.quiz.entity.QuizPublication;
import ls.co.elearner.quiz.repository.PractiseQuizRepository;
import ls.co.elearner.quiz.repository.QuizAttemptRepository;
import ls.co.elearner.quiz.repository.QuizPublicationRepository;
import ls.co.elearner.quiz.service.QuizAttemptState;
import ls.co.elearner.quiz.service.QuizServiceImpl;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LearnerAssessmentServiceImpl implements LearnerAssessmentService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int QUIZ_AVERAGE_WINDOW = 15;

    private final LearnerRepository learnerRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentMarkRepository assessmentMarkRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizPublicationRepository quizPublicationRepository;
    private final PractiseQuizRepository practiseQuizRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final Clock clock;

    public LearnerAssessmentServiceImpl(LearnerRepository learnerRepository,
                                        AssessmentRepository assessmentRepository,
                                        AssessmentMarkRepository assessmentMarkRepository,
                                        QuizAttemptRepository quizAttemptRepository,
                                        QuizPublicationRepository quizPublicationRepository,
                                        PractiseQuizRepository practiseQuizRepository,
                                        TimetableEntryRepository timetableEntryRepository,
                                        Clock clock) {
        this.learnerRepository = learnerRepository;
        this.assessmentRepository = assessmentRepository;
        this.assessmentMarkRepository = assessmentMarkRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.quizPublicationRepository = quizPublicationRepository;
        this.practiseQuizRepository = practiseQuizRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.clock = clock;
    }

    @Override
    public LearnerDashboardResponse getLearnerDashboard(AuthenticatedUser caller, Long learnerId) {
        Learner learner = ownLearner(caller, learnerId);
        BigDecimal quizAverage = selfStartedQuizAverage(learner);
        LearnerAssessmentsResponse assessments = getLearnerAssessments(caller, learnerId);
        if (learner.getGroup() == null) {
            return new LearnerDashboardResponse(null, null, 0, quizAverage, List.of(), List.of(), List.of());
        }
        LocalDate today = LocalDate.now(clock);

        Map<Long, BigDecimal> overall = overallAveragesFor(learner);
        BigDecimal average = overall.containsKey(learnerId) ? round1(overall.get(learnerId)) : null;
        Integer position = average == null ? null : denseRank(overall, learnerId);

        List<DueAssignmentDto> dueAssignments = assessments.assessments().stream()
                .filter(i -> i.kind() == AssessmentKind.ASSIGNMENT)
                .filter(i -> "NOT_COMPLETED".equals(i.status()))
                .filter(i -> i.dueDate() != null && !i.dueDate().isBefore(today))
                .map(i -> new DueAssignmentDto(i.assessmentId(), i.subjectName(), i.title(), i.dueDate(), i.maxScore()))
                .toList();

        List<UpcomingWorkDto> upcomingWork = assessments.assessments().stream()
                .filter(i -> i.dueDate() != null && !i.dueDate().isBefore(today))
                .map(i -> new UpcomingWorkDto(learner.getGroup().getId(), i.subjectId(), i.kind(), i.title(), i.dueDate()))
                .toList();

        List<LearnerDashboardResponse.DashboardSubjectDto> subjects = assessments.subjects().stream()
                .map(s -> new LearnerDashboardResponse.DashboardSubjectDto(
                        s.subjectId(), s.subjectName(), s.learnerAverage(), s.classAverage(), s.position(), s.classSize()))
                .toList();

        return new LearnerDashboardResponse(average, position, overall.size(), quizAverage,
                subjects, dueAssignments, upcomingWork);
    }

    /** Mean score of the learner's completed self-started quizzes, or null when there are none. */
    private BigDecimal selfStartedQuizAverage(Learner learner) {
        List<PractiseQuiz> completed = practiseQuizRepository.findByLearnerIdOrderByStartedAtDesc(learner.getId())
                .stream()
                .filter(q -> q.getCompletedAt() != null)
                .limit(QUIZ_AVERAGE_WINDOW)
                .toList();
        if (completed.isEmpty()) {
            return null;
        }
        long total = 0;
        for (PractiseQuiz quiz : completed) {
            total += QuizServiceImpl.scoreAnswers(quiz.getQuestions(), quiz.getAnswers(), quiz.getDurationsMs()).percent();
        }
        return round1(BigDecimal.valueOf(total).divide(BigDecimal.valueOf(completed.size()), 4, RoundingMode.HALF_UP));
    }

    private Map<Long, BigDecimal> overallAveragesFor(Learner learner) {
        List<Assessment> groupAssessments = assessmentRepository.findByGroupIdOrderByDueDateAscIdAsc(learner.getGroup().getId());
        if (groupAssessments.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = groupAssessments.stream().map(Assessment::getId).toList();
        Map<Long, List<AssessmentMark>> classMarks = assessmentMarkRepository.findByAssessmentIdIn(ids)
                .stream()
                .collect(Collectors.groupingBy(m -> m.getLearner().getId()));

        return progressAverages(groupAssessments, classMarks);
    }

    private Learner ownLearner(AuthenticatedUser caller, Long learnerId) {
        Learner learner = learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
        if (learner.getProfile() == null || !Objects.equals(learner.getProfile().getId(), caller.profileId())) {
            throw new ApiException("You can only view your own assessments", HttpStatus.FORBIDDEN);
        }
        return learner;
    }

    @Override
    public LearnerAssessmentsResponse getLearnerAssessments(AuthenticatedUser caller, Long learnerId) {
        Learner learner = ownLearner(caller, learnerId);
        if (learner.getGroup() == null) {
            return new LearnerAssessmentsResponse(List.of(), List.of(), List.of());
        }

        List<Assessment> assessments = assessmentRepository.findByGroupIdOrderByDueDateAscIdAsc(learner.getGroup().getId());
        if (assessments.isEmpty()) {
            return new LearnerAssessmentsResponse(List.of(), List.of(), List.of());
        }
        List<Long> assessmentIds = assessments.stream().map(Assessment::getId).toList();

        Map<Long, BigDecimal> learnerScores = new LinkedHashMap<>();
        for (AssessmentMark mark : assessmentMarkRepository.findByAssessmentIdInAndLearnerId(assessmentIds, learnerId)) {
            learnerScores.put(mark.getAssessment().getId(), mark.getScore());
        }

        Map<Long, List<AssessmentMark>> classMarks = assessmentMarkRepository.findByAssessmentIdIn(assessmentIds)
                .stream()
                .collect(Collectors.groupingBy(m -> m.getLearner().getId()));

        Map<Long, BigDecimal> classAverageByAssessment = new LinkedHashMap<>();
        Map<Long, List<BigDecimal>> percentsByAssessment = new LinkedHashMap<>();
        for (List<AssessmentMark> perLearner : classMarks.values()) {
            for (AssessmentMark mark : perLearner) {
                BigDecimal p = percent(mark.getScore(), mark.getAssessment().getMaxScore());
                if (p != null) {
                    percentsByAssessment.computeIfAbsent(mark.getAssessment().getId(), k -> new ArrayList<>()).add(p);
                }
            }
        }
        percentsByAssessment.forEach((id, values) -> classAverageByAssessment.put(id, round1(mean(values))));

        List<Long> quizIds = assessments.stream()
                .filter(a -> a.getQuiz() != null)
                .map(a -> a.getQuiz().getId())
                .distinct()
                .toList();
        Map<Long, List<QuizAttempt>> attemptsByQuiz = new LinkedHashMap<>();
        Map<Long, QuizPublication> publicationByQuiz = new LinkedHashMap<>();
        if (!quizIds.isEmpty()) {
            for (QuizAttempt attempt : quizAttemptRepository.findByQuizIdIn(quizIds)) {
                if (attempt.getLearner() != null && Objects.equals(attempt.getLearner().getId(), learnerId)) {
                    attemptsByQuiz.computeIfAbsent(attempt.getQuiz().getId(), k -> new ArrayList<>()).add(attempt);
                }
            }
            for (QuizPublication publication : quizPublicationRepository.findByQuizIdIn(quizIds)) {
                publicationByQuiz.put(publication.getQuiz().getId(), publication);
            }
        }

        List<AssessmentItemDto> items = new ArrayList<>();
        List<AssessmentMarkDto> marks = new ArrayList<>();
        Map<Long, List<Assessment>> bySubject = new LinkedHashMap<>();
        for (Assessment assessment : assessments) {
            bySubject.computeIfAbsent(assessment.getSubject().getId(), k -> new ArrayList<>()).add(assessment);
            BigDecimal score = learnerScores.get(assessment.getId());
            Long quizId = assessment.getQuiz() == null ? null : assessment.getQuiz().getId();
            String attemptStatus = null;
            Long openAttemptId = null;
            Integer completedCount = null;
            MyQuizRowResponse.Latest latest = null;
            Integer bestPercent = null;
            String publishedByName = null;
            if (quizId != null) {
                Quiz quiz = assessment.getQuiz();
                List<QuizAttempt> ascending = new ArrayList<>(attemptsByQuiz.getOrDefault(quizId, List.of()));
                Collections.reverse(ascending);
                QuizAttemptState state = QuizAttemptState.of(quiz, ascending);
                attemptStatus = state.status();
                openAttemptId = state.openAttemptId();
                completedCount = state.completedCount();
                latest = state.latest();
                bestPercent = state.bestPercent();
                QuizPublication publication = publicationByQuiz.get(quizId);
                publishedByName = publication == null ? null : fullName(publication.getPublishedBy());
            }
            items.add(new AssessmentItemDto(
                    assessment.getId(),
                    quizId,
                    assessment.getSubject().getId(),
                    assessment.getSubject().getName(),
                    assessment.getTitle(),
                    assessment.getKind(),
                    assessment.getDueDate(),
                    assessment.getMaxScore(),
                    score == null ? "NOT_COMPLETED" : "MARKED",
                    score,
                    percent(score, assessment.getMaxScore()),
                    attemptStatus,
                    openAttemptId,
                    completedCount,
                    latest,
                    bestPercent,
                    publishedByName));
            if (score == null) {
                continue;
            }
            marks.add(new AssessmentMarkDto(
                    assessment.getId(),
                    assessment.getSubject().getId(),
                    assessment.getSubject().getName(),
                    assessment.getTitle(),
                    assessment.getKind(),
                    assessment.getDueDate(),
                    assessment.getMaxScore(),
                    score,
                    percent(score, assessment.getMaxScore()),
                    classAverageByAssessment.get(assessment.getId())));
        }

        List<SubjectSummaryDto> subjects = new ArrayList<>();
        for (Map.Entry<Long, List<Assessment>> entry : bySubject.entrySet()) {
            Map<Long, BigDecimal> learnerAverages = progressAverages(entry.getValue(), classMarks);
            BigDecimal learnerAverage = learnerAverages.get(learnerId);
            Integer position = learnerAverage == null ? null : denseRank(learnerAverages, learnerId);
            BigDecimal classAverage = learnerAverages.isEmpty() ? null : mean(new ArrayList<>(learnerAverages.values()));
            subjects.add(new SubjectSummaryDto(
                    entry.getKey(),
                    entry.getValue().get(0).getSubject().getName(),
                    learnerAverage == null ? null : round1(learnerAverage),
                    classAverage == null ? null : round1(classAverage),
                    position,
                    learnerAverages.size()));
        }

        Set<Long> withMarks = subjects.stream().map(SubjectSummaryDto::subjectId).collect(Collectors.toSet());
        if (learner.getGroup() != null) {
            for (TimetableEntry entry : timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(learner.getGroup().getId())) {
                Subject subject = entry.getSubject();
                if (subject != null && withMarks.add(subject.getId())) {
                    subjects.add(new SubjectSummaryDto(subject.getId(), subject.getName(), null, null, null, 0));
                }
            }
        }

        subjects.sort(Comparator.comparing(SubjectSummaryDto::subjectName));
        items.sort(Comparator.comparing(AssessmentItemDto::dueDate).thenComparing(AssessmentItemDto::assessmentId));
        marks.sort(Comparator.comparing(AssessmentMarkDto::dueDate).thenComparing(AssessmentMarkDto::assessmentId));
        return new LearnerAssessmentsResponse(subjects, items, marks);
    }

    private static String fullName(Profile profile) {
        if (profile == null) {
            return "";
        }
        String first = profile.getFirstName() == null ? "" : profile.getFirstName().trim();
        String last = profile.getLastName() == null ? "" : profile.getLastName().trim();
        return (first + " " + last).trim();
    }

    private static BigDecimal percent(BigDecimal score, BigDecimal maxScore) {
        if (score == null || maxScore == null || maxScore.signum() == 0) {
            return null;
        }
        return score.multiply(HUNDRED).divide(maxScore, 4, RoundingMode.HALF_UP);
    }

    private static final Set<AssessmentKind> PROGRESS_KINDS = Set.of(AssessmentKind.ASSIGNMENT, AssessmentKind.TEST,
            AssessmentKind.EXAM, AssessmentKind.QUIZ);
    private static final BigDecimal QUARTER = new BigDecimal("25");

    private static Map<Long, BigDecimal> progressAverages(List<Assessment> assessments,
                                                          Map<Long, List<AssessmentMark>> classMarks) {
        Map<Long, List<AssessmentMark>> marksByAssessment = new LinkedHashMap<>();
        classMarks.values().forEach(list -> list.forEach(m ->
                marksByAssessment.computeIfAbsent(m.getAssessment().getId(), k -> new ArrayList<>()).add(m)));
        Set<Long> learnerIds = new LinkedHashSet<>();
        marksByAssessment.values().forEach(list -> list.forEach(m -> learnerIds.add(m.getLearner().getId())));
        Map<Long, BigDecimal> averages = new LinkedHashMap<>();
        for (Long id : learnerIds) {
            BigDecimal average = progressAverageFor(id, assessments, marksByAssessment);
            if (average != null) {
                averages.put(id, average);
            }
        }
        return averages;
    }

    private static BigDecimal progressAverageFor(Long learnerId, List<Assessment> assessments,
                                                 Map<Long, List<AssessmentMark>> marksByAssessment) {
        Map<AssessmentKind, BigDecimal> bucketAverages = new EnumMap<>(AssessmentKind.class);
        for (AssessmentKind kind : PROGRESS_KINDS) {
            List<BigDecimal> results = new ArrayList<>();
            for (Assessment a : assessments) {
                if (progressBucketOf(a.getKind()) != kind || a.getMaxScore() == null || a.getMaxScore().signum() == 0) {
                    continue;
                }
                marksByAssessment.getOrDefault(a.getId(), List.of()).stream()
                        .filter(m -> m.getLearner().getId().equals(learnerId))
                        .findFirst()
                        .ifPresent(m -> results.add(percent(m.getScore(), a.getMaxScore())));
            }
            if (!results.isEmpty()) {
                bucketAverages.put(kind, mean(results));
            }
        }
        if (bucketAverages.isEmpty()) {
            return null;
        }
        BigDecimal weightedSum = BigDecimal.ZERO;
        BigDecimal weightTotal = BigDecimal.ZERO;
        for (BigDecimal average : bucketAverages.values()) {
            weightedSum = weightedSum.add(average.multiply(QUARTER));
            weightTotal = weightTotal.add(QUARTER);
        }
        return weightedSum.divide(weightTotal, 4, RoundingMode.HALF_UP);
    }

    private static AssessmentKind progressBucketOf(AssessmentKind kind) {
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

    private static BigDecimal mean(List<BigDecimal> values) {
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal round1(BigDecimal value) {
        return value.setScale(1, RoundingMode.HALF_UP);
    }
}
