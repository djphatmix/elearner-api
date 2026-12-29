package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.AssessmentRequest;
import ls.co.elearner.assessment.dto.AssessmentResponse;
import ls.co.elearner.assessment.dto.LearnerOverviewRow;
import ls.co.elearner.assessment.dto.MarkSheetResponse;
import ls.co.elearner.assessment.dto.PerformanceResponse;
import ls.co.elearner.assessment.dto.SaveMarksRequest;
import ls.co.elearner.assessment.dto.TeacherLearnerRow;
import ls.co.elearner.assessment.entity.Assessment;
import ls.co.elearner.assessment.entity.AssessmentCategory;
import ls.co.elearner.assessment.entity.AssessmentKind;
import ls.co.elearner.assessment.entity.AssessmentMark;
import ls.co.elearner.assessment.repository.AssessmentMarkRepository;
import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.medicalrecord.repository.MedicalRecordRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.term.repository.TermRepository;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import lombok.RequiredArgsConstructor;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
@RequiredArgsConstructor
public class AssessmentServiceImpl implements AssessmentService {

    private static final List<AssessmentKind> KINDS = List.of(AssessmentKind.ASSIGNMENT, AssessmentKind.TEST, AssessmentKind.EXAM, AssessmentKind.QUIZ);
    private static final Map<AssessmentKind, AssessmentKind> BUCKET_OF = Map.of(
            AssessmentKind.ASSIGNMENT, AssessmentKind.ASSIGNMENT,
            AssessmentKind.CLASSWORK, AssessmentKind.ASSIGNMENT,
            AssessmentKind.HOMEWORK, AssessmentKind.ASSIGNMENT,
            AssessmentKind.GROUP_WORK, AssessmentKind.ASSIGNMENT,
            AssessmentKind.TEST, AssessmentKind.TEST,
            AssessmentKind.EXAM, AssessmentKind.EXAM,
            AssessmentKind.MOCK_EXAM, AssessmentKind.TEST,
            AssessmentKind.PRACTICE_TEST, AssessmentKind.TEST,
            AssessmentKind.QUIZ, AssessmentKind.QUIZ);
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal EQUAL_WEIGHT = new BigDecimal("25");
    private static final BigDecimal ZERO_WEIGHT = BigDecimal.ZERO;

    private final TeacherRepository teacherRepository;
    private final TermRepository termRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentMarkRepository assessmentMarkRepository;
    private final LearnerRepository learnerRepository;
    private final SubjectRepository subjectRepository;
    private final GroupRepository groupRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AssessmentResponse> listAssessments(Long profileId, Long groupId, Long subjectId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        List<Assessment> assessments = assessmentRepository.findByAccountIdAndGroupId(accountId, groupId).stream()
                .filter(a -> subjectId == null || a.getSubject().getId().equals(subjectId))
                .filter(a -> timetableEntryRepository
                        .existsByTeacherProfileIdAndGroupIdAndSubjectId(profileId, groupId, a.getSubject().getId()))
                .toList();
        return toResponses(assessments);
    }

    @Override
    public AssessmentResponse createAssessment(Long profileId, Long groupId, AssessmentRequest request, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        AssessmentKind kind = parseKind(request.kind());
        AssessmentCategory category = parseCategory(kind, request.category());
        requireTeachesSubject(profileId, groupId, request.subjectId());
        LocalDate today = LocalDate.now();
        LocalDate assignedDate = request.assignedDate() == null ? today : request.assignedDate();
        if (assignedDate.isAfter(today)) {
            throw new ApiException("Effective date cannot be in the future", HttpStatus.BAD_REQUEST);
        }
        requireValidDates(request, assignedDate);
        requireWithinSchoolYear(accountId, assignedDate, today);

        Group group = groupRepository.findByIdAndGradeAccountId(groupId, accountId)
                .orElseThrow(() -> new ApiException("Class not found", HttpStatus.NOT_FOUND));
        Subject subject = subjectRepository.findByIdAndAccountId(request.subjectId(), accountId)
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));

        Assessment assessment = new Assessment();
        assessment.setAccountId(accountId);
        assessment.setGroup(group);
        assessment.setSubject(subject);
        assessment.setKind(kind);
        assessment.setCategory(category);
        assessment.setTitle(request.title().trim());
        assessment.setDescription(request.description());
        assessment.setAssignedDate(assignedDate);
        assessment.setDueDate(request.dueDate());
        assessment.setMaxScore(request.maxScore());
        assessment = assessmentRepository.save(assessment);
        return toResponse(assessment, 0, learnerCount(groupId));
    }

    @Override
    public AssessmentResponse updateAssessment(Long profileId, Long id, AssessmentRequest request, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        Assessment assessment = requireOwnedAssessment(id, accountId);
        Long groupId = assessment.getGroup().getId();
        requireTeachesSubject(profileId, groupId, request.subjectId());
        LocalDate assignedDate = request.assignedDate() != null ? request.assignedDate() : assessment.getAssignedDate();
        if (assignedDate.isAfter(LocalDate.now())) {
            throw new ApiException("The effective date cannot be in the future", HttpStatus.BAD_REQUEST);
        }
        requireValidDates(request, assignedDate);
        if (!assignedDate.equals(assessment.getAssignedDate())) {
            requireWithinSchoolYear(accountId, assignedDate, LocalDate.now());
        }
        AssessmentKind kind = parseKind(request.kind());
        AssessmentCategory category = parseCategory(kind, request.category());

        List<AssessmentMark> existingMarks = assessmentMarkRepository.findByAssessmentId(id);
        boolean anyExceedsNewMax = existingMarks.stream()
                .anyMatch(m -> m.getScore().compareTo(request.maxScore()) > 0);
        if (anyExceedsNewMax) {
            throw new ApiException("Cannot lower the max score below an already recorded mark", HttpStatus.BAD_REQUEST);
        }

        Subject subject = subjectRepository.findByIdAndAccountId(request.subjectId(), accountId)
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));

        assessment.setSubject(subject);
        assessment.setKind(kind);
        assessment.setCategory(category);
        assessment.setTitle(request.title().trim());
        assessment.setDescription(request.description());
        assessment.setAssignedDate(assignedDate);
        assessment.setDueDate(request.dueDate());
        assessment.setMaxScore(request.maxScore());
        assessment = assessmentRepository.save(assessment);
        return toResponse(assessment, existingMarks.size(), learnerCount(groupId));
    }

    @Override
    public void deleteAssessment(Long profileId, Long id, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        Assessment assessment = requireOwnedAssessment(id, accountId);
        requireTeachesSubject(profileId, assessment.getGroup().getId(), assessment.getSubject().getId());
        assessmentMarkRepository.deleteByAssessmentId(id);
        assessmentRepository.delete(assessment);
    }

    @Override
    @Transactional(readOnly = true)
    public MarkSheetResponse getMarks(Long profileId, Long id, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        Assessment assessment = requireOwnedAssessment(id, accountId);
        requireTeachesSubject(profileId, assessment.getGroup().getId(), assessment.getSubject().getId());

        List<Learner> learners = learnerRepository
                .findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(assessment.getGroup().getId());
        Map<Long, BigDecimal> scoresByLearner = new LinkedHashMap<>();
        for (AssessmentMark mark : assessmentMarkRepository.findByAssessmentId(id)) {
            scoresByLearner.put(mark.getLearner().getId(), mark.getScore());
        }
        List<MarkSheetResponse.MarkRow> rows = learners.stream()
                .map(l -> new MarkSheetResponse.MarkRow(l.getId(), l.getProfile().getFirstName(), l.getProfile().getLastName(),
                        scoresByLearner.get(l.getId())))
                .toList();
        return new MarkSheetResponse(toResponse(assessment, scoresByLearner.size(), learners.size()), rows);
    }

    @Override
    public AssessmentResponse saveMarks(Long profileId, Long id, SaveMarksRequest request, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        Assessment assessment = requireOwnedAssessment(id, accountId);
        requireTeachesSubject(profileId, assessment.getGroup().getId(), assessment.getSubject().getId());

        List<Learner> classLearners = learnerRepository
                .findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(assessment.getGroup().getId());
        Map<Long, Learner> learnersById = new LinkedHashMap<>();
        classLearners.forEach(l -> learnersById.put(l.getId(), l));

        Map<Long, BigDecimal> scoresByLearner = new LinkedHashMap<>();
        for (SaveMarksRequest.MarkEntryDto entry : request.entries()) {
            if (entry.score() == null) {
                continue;
            }
            Learner learner = learnersById.get(entry.learnerId());
            if (learner == null) {
                throw new ApiException("Learner is not in this class", HttpStatus.BAD_REQUEST);
            }
            if (entry.score().compareTo(BigDecimal.ZERO) < 0 || entry.score().compareTo(assessment.getMaxScore()) > 0) {
                throw new ApiException("Score must be between 0 and " + assessment.getMaxScore(), HttpStatus.BAD_REQUEST);
            }
            scoresByLearner.put(learner.getId(), entry.score());
        }

        assessmentMarkRepository.deleteByAssessmentId(id);
        assessmentMarkRepository.flush();

        List<AssessmentMark> toSave = new ArrayList<>();
        scoresByLearner.forEach((learnerId, score) -> {
            AssessmentMark mark = new AssessmentMark();
            mark.setAssessment(assessment);
            mark.setLearner(learnersById.get(learnerId));
            mark.setScore(score);
            toSave.add(mark);
        });
        assessmentMarkRepository.saveAll(toSave);
        int markedCount = toSave.size();
        return toResponse(assessment, markedCount, classLearners.size());
    }

    @Override
    @Transactional(readOnly = true)
    public PerformanceResponse getPerformance(Long profileId, Long groupId, Long subjectId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        requireTeachesSubject(profileId, groupId, subjectId);
        Subject subject = subjectRepository.findByIdAndAccountId(subjectId, accountId)
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        return buildPerformance(accountId, groupId, subject, null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public PerformanceResponse getTermPerformance(Long profileId, Long groupId, Long subjectId,
                                                  LocalDate from, LocalDate to, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        requireTeachesSubject(profileId, groupId, subjectId);
        Subject subject = subjectRepository.findByIdAndAccountId(subjectId, accountId)
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        return buildPerformance(accountId, groupId, subject, from, to);
    }

    private PerformanceResponse buildPerformance(Long accountId, Long groupId, Subject subject) {
        return buildPerformance(accountId, groupId, subject, null, null);
    }

    private PerformanceResponse buildPerformance(Long accountId, Long groupId, Subject subject,
                                                 LocalDate from, LocalDate to) {
        EnumMap<AssessmentKind, BigDecimal> rawWeights = new EnumMap<>(AssessmentKind.class);
        boolean usingDefault;
        BigDecimal aw = subject.getAssignmentWeight();
        BigDecimal tw = subject.getTestWeight();
        BigDecimal ew = subject.getExamWeight();
        BigDecimal qw = subject.getQuizWeight();
        BigDecimal sum = nz(aw).add(nz(tw)).add(nz(ew)).add(nz(qw));
        if (aw == null && tw == null && ew == null && qw == null || sum.compareTo(BigDecimal.ZERO) <= 0) {
            rawWeights.put(AssessmentKind.ASSIGNMENT, EQUAL_WEIGHT);
            rawWeights.put(AssessmentKind.TEST, EQUAL_WEIGHT);
            rawWeights.put(AssessmentKind.EXAM, EQUAL_WEIGHT);
            rawWeights.put(AssessmentKind.QUIZ, EQUAL_WEIGHT);
            usingDefault = true;
        } else {
            rawWeights.put(AssessmentKind.ASSIGNMENT, nz(aw));
            rawWeights.put(AssessmentKind.TEST, nz(tw));
            rawWeights.put(AssessmentKind.EXAM, nz(ew));
            rawWeights.put(AssessmentKind.QUIZ, nz(qw));
            usingDefault = false;
        }
        BigDecimal quizWeight = rawWeights.get(AssessmentKind.QUIZ);
        BigDecimal totalWeight = rawWeights.values().stream().reduce(ZERO_WEIGHT, BigDecimal::add);

        List<Assessment> work = assessmentRepository.findByAccountIdAndGroupIdAndSubjectId(accountId, groupId, subject.getId());
        if (from != null && to != null) {
            work = work.stream()
                    .filter(a -> a.getAssignedDate() != null
                            && !a.getAssignedDate().isBefore(from)
                            && !a.getAssignedDate().isAfter(to))
                    .toList();
        }
        List<Long> assessmentIds = work.stream().map(Assessment::getId).toList();
        Map<Long, List<AssessmentMark>> marksByAssessment = assessmentIds.isEmpty() ? Map.of() :
                assessmentMarkRepository.findByAssessmentIdIn(assessmentIds).stream()
                        .collect(java.util.stream.Collectors.groupingBy(m -> m.getAssessment().getId()));

        Map<String, PerformanceResponse.CountDto> counts = new LinkedHashMap<>();
        for (AssessmentKind kind : KINDS) {
            List<Assessment> ofKind = work.stream().filter(a -> BUCKET_OF.get(a.getKind()) == kind).toList();
            long marked = ofKind.stream().filter(a -> marksByAssessment.containsKey(a.getId())
                    && !marksByAssessment.get(a.getId()).isEmpty()).count();
            counts.put(kind.name(), new PerformanceResponse.CountDto(ofKind.size(), (int) marked));
        }

        List<Learner> learners = learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(groupId);
        List<PerformanceResponse.PerformanceRowDto> rows = new ArrayList<>();
        for (Learner learner : learners) {
            Map<AssessmentKind, BigDecimal> percents = new EnumMap<>(AssessmentKind.class);
            for (AssessmentKind kind : KINDS) {
                BigDecimal scoreSum = BigDecimal.ZERO;
                BigDecimal maxSum = BigDecimal.ZERO;
                boolean any = false;
                for (Assessment a : work) {
                    if (BUCKET_OF.get(a.getKind()) != kind) {
                        continue;
                    }
                    for (AssessmentMark m : marksByAssessment.getOrDefault(a.getId(), List.of())) {
                        if (m.getLearner().getId().equals(learner.getId())) {
                            scoreSum = scoreSum.add(m.getScore());
                            maxSum = maxSum.add(a.getMaxScore());
                            any = true;
                        }
                    }
                }
                if (any && maxSum.compareTo(BigDecimal.ZERO) > 0) {
                    percents.put(kind, scoreSum.multiply(HUNDRED).divide(maxSum, 4, RoundingMode.HALF_UP));
                }
            }
            BigDecimal weightedSum = BigDecimal.ZERO;
            BigDecimal weightUsed = BigDecimal.ZERO;
            for (Map.Entry<AssessmentKind, BigDecimal> e : percents.entrySet()) {
                BigDecimal weight = rawWeights.get(e.getKey());
                if (weight != null && weight.compareTo(BigDecimal.ZERO) > 0) {
                    weightedSum = weightedSum.add(e.getValue().multiply(weight));
                    weightUsed = weightUsed.add(weight);
                }
            }
            BigDecimal average = weightUsed.compareTo(BigDecimal.ZERO) > 0
                    ? weightedSum.divide(weightUsed, 4, RoundingMode.HALF_UP) : null;
            rows.add(new PerformanceResponse.PerformanceRowDto(
                    learner.getId(), learner.getProfile().getFirstName(), learner.getProfile().getLastName(),
                    round1(percents.get(AssessmentKind.ASSIGNMENT)),
                    round1(percents.get(AssessmentKind.TEST)),
                    round1(percents.get(AssessmentKind.EXAM)),
                    round1(percents.get(AssessmentKind.QUIZ)),
                    round1(average)));
        }

        Map<String, BigDecimal> weighting = new LinkedHashMap<>();
        if (totalWeight.compareTo(BigDecimal.ZERO) > 0) {
            weighting.put("ASSIGNMENT", round1(rawWeights.get(AssessmentKind.ASSIGNMENT).multiply(HUNDRED).divide(totalWeight, 4, RoundingMode.HALF_UP)));
            weighting.put("TEST", round1(rawWeights.get(AssessmentKind.TEST).multiply(HUNDRED).divide(totalWeight, 4, RoundingMode.HALF_UP)));
            weighting.put("EXAM", round1(rawWeights.get(AssessmentKind.EXAM).multiply(HUNDRED).divide(totalWeight, 4, RoundingMode.HALF_UP)));
            weighting.put("QUIZ", round1(quizWeight.multiply(HUNDRED).divide(totalWeight, 4, RoundingMode.HALF_UP)));
        }

        PerformanceResponse.PerformanceRowDto classAverage = new PerformanceResponse.PerformanceRowDto(
                null, null, null,
                round1(meanOf(rows, PerformanceResponse.PerformanceRowDto::assignments)),
                round1(meanOf(rows, PerformanceResponse.PerformanceRowDto::tests)),
                round1(meanOf(rows, PerformanceResponse.PerformanceRowDto::exams)),
                round1(meanOf(rows, PerformanceResponse.PerformanceRowDto::quizzes)),
                round1(meanOf(rows, PerformanceResponse.PerformanceRowDto::average)));

        return new PerformanceResponse(weighting, usingDefault, counts, rows, classAverage);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LearnerOverviewRow> getOverview(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();
        boolean fullView = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN;

        Set<Long> gradeIds = new LinkedHashSet<>();
        Map<Long, Set<Long>> teachingSubjectsByGroup = new LinkedHashMap<>();
        for (TimetableEntry entry : timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(profileId)) {
            gradeIds.add(entry.getGroup().getGrade().getId());
            teachingSubjectsByGroup.computeIfAbsent(entry.getGroup().getId(), k -> new LinkedHashSet<>())
                    .add(entry.getSubject().getId());
        }

        List<LearnerOverviewRow> result = new ArrayList<>();
        for (Long gradeId : gradeIds) {
            result.addAll(overviewForGrade(gradeId, accountId, fullView, teachingSubjectsByGroup));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherLearnerRow> getTeacherLearners(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        Long accountId = teacher.getProfile().getAccount().getId();

        Set<Long> groupIds = new LinkedHashSet<>();
        Set<Long> gradeIds = new LinkedHashSet<>();
        for (TimetableEntry entry : timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(profileId)) {
            groupIds.add(entry.getGroup().getId());
            gradeIds.add(entry.getGroup().getGrade().getId());
        }

        List<TeacherLearnerRow> rows = new ArrayList<>();
        for (Long gradeId : gradeIds) {
            Map<Long, BigDecimal> overallByLearner = gradeOveralls(gradeId, accountId);
            Map<Long, Integer> positions = competitionPositions(overallByLearner);
            for (Group group : groupRepository.findByGradeIdOrderByNameAsc(gradeId)) {
                if (!groupIds.contains(group.getId())) {
                    continue;
                }
                List<Learner> learners = learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(group.getId());
                Set<Long> withConditions = new HashSet<>(medicalRecordRepository.findLearnerIdsWithConditions(
                        learners.stream().map(Learner::getId).toList()));
                for (Learner learner : learners) {
                    rows.add(new TeacherLearnerRow(learner.getId(), group.getId(), gradeId, group.getName(),
                            group.getGrade().getName(), learner.getProfile().getFirstName(),
                            learner.getProfile().getLastName(), learner.getStudentNumber(), learner.getGender(),
                            learner.getDateOfBirth(), withConditions.contains(learner.getId()),
                            overallByLearner.get(learner.getId()), positions.get(learner.getId()),
                            positions.size()));
                }
            }
        }
        return rows;
    }

    /**
     * Each learner's overall average across the subjects taught in their grade (a plain mean of their
     * per-subject averages, rounded to one decimal). Learners with no marks have no entry.
     */
    private Map<Long, BigDecimal> gradeOveralls(Long gradeId, Long accountId) {
        Map<Long, List<BigDecimal>> perSubject = new LinkedHashMap<>();
        for (Group group : groupRepository.findByGradeIdOrderByNameAsc(gradeId)) {
            Map<Long, Subject> subjectsById = new LinkedHashMap<>();
            for (TimetableEntry entry : timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(group.getId())) {
                subjectsById.putIfAbsent(entry.getSubject().getId(), entry.getSubject());
            }
            for (Subject subject : subjectsById.values()) {
                for (PerformanceResponse.PerformanceRowDto row : buildPerformance(accountId, group.getId(), subject).learners()) {
                    if (row.average() != null) {
                        perSubject.computeIfAbsent(row.learnerId(), k -> new ArrayList<>()).add(row.average());
                    }
                }
            }
        }
        Map<Long, BigDecimal> overall = new LinkedHashMap<>();
        perSubject.forEach((learnerId, averages) -> overall.put(learnerId, round1(meanOfValues(averages))));
        return overall;
    }

    /** Competition ranking across the grade: 1 + the number of distinct overall averages strictly higher. */
    private Map<Long, Integer> competitionPositions(Map<Long, BigDecimal> overallByLearner) {
        List<BigDecimal> distinctDesc = overallByLearner.values().stream().distinct()
                .sorted(Comparator.reverseOrder()).toList();
        Map<Long, Integer> positions = new LinkedHashMap<>();
        overallByLearner.forEach((learnerId, overall) -> positions.put(learnerId, distinctDesc.indexOf(overall) + 1));
        return positions;
    }

    private List<LearnerOverviewRow> overviewForGrade(Long gradeId, Long accountId, boolean fullView,
                                                      Map<Long, Set<Long>> teachingSubjectsByGroup) {
        Map<Long, LearnerTally> tallies = new LinkedHashMap<>();
        for (Group group : groupRepository.findByGradeIdOrderByNameAsc(gradeId)) {
            Set<Long> teachingSubjects = teachingSubjectsByGroup.get(group.getId());
            if (!fullView && teachingSubjects == null) {
                continue;
            }
            String gradeName = group.getGrade().getName();
            for (Learner learner : learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(group.getId())) {
                tallies.put(learner.getId(), new LearnerTally(learner.getId(), group.getId(), gradeId,
                        group.getName(), gradeName,
                        learner.getProfile().getFirstName(), learner.getProfile().getLastName(), new ArrayList<>()));
            }

            Map<Long, Subject> subjectsById = new LinkedHashMap<>();
            for (TimetableEntry entry : timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(group.getId())) {
                Subject subject = entry.getSubject();
                if (fullView || teachingSubjects.contains(subject.getId())) {
                    subjectsById.putIfAbsent(subject.getId(), subject);
                }
            }

            for (Subject subject : subjectsById.values()) {
                PerformanceResponse performance = buildPerformance(accountId, group.getId(), subject);
                if (fullView) {
                    for (PerformanceResponse.PerformanceRowDto row : performance.learners()) {
                        LearnerTally tally = tallies.get(row.learnerId());
                        if (tally != null && row.average() != null) {
                            tally.subjects().add(new LearnerOverviewRow.SubjectAverage(subject.getId(), subject.getName(), row.average()));
                        }
                    }
                } else if (performance.classAverage().average() != null) {
                    BigDecimal classAverage = performance.classAverage().average();
                    for (PerformanceResponse.PerformanceRowDto row : performance.learners()) {
                        LearnerTally tally = tallies.get(row.learnerId());
                        if (tally != null) {
                            tally.subjects().add(new LearnerOverviewRow.SubjectAverage(subject.getId(), subject.getName(), classAverage));
                        }
                    }
                }
            }
        }

        Map<Long, BigDecimal> overallById = new LinkedHashMap<>();
        if (fullView) {
            for (LearnerTally tally : tallies.values()) {
                if (!tally.subjects().isEmpty()) {
                    overallById.put(tally.learnerId(), round1(meanOfValues(
                            tally.subjects().stream().map(LearnerOverviewRow.SubjectAverage::average).toList())));
                }
            }
        }
        Map<Long, List<BigDecimal>> overallsByGroup = new LinkedHashMap<>();
        for (LearnerTally tally : tallies.values()) {
            BigDecimal overall = overallById.get(tally.learnerId());
            if (overall != null) {
                overallsByGroup.computeIfAbsent(tally.groupId(), k -> new ArrayList<>()).add(overall);
            }
        }

        List<LearnerOverviewRow> rows = new ArrayList<>();
        for (LearnerTally tally : tallies.values()) {
            BigDecimal overall = overallById.get(tally.learnerId());
            Integer position = null;
            Integer classSize = null;
            if (overall != null) {
                List<BigDecimal> classOveralls = overallsByGroup.get(tally.groupId());
                List<BigDecimal> distinctOveralls = classOveralls.stream().distinct()
                        .sorted(Comparator.reverseOrder()).toList();
                position = distinctOveralls.indexOf(overall) + 1;
                classSize = classOveralls.size();
            }
            rows.add(new LearnerOverviewRow(tally.learnerId(), tally.groupId(), tally.gradeId(),
                    tally.groupName(), tally.gradeName(),
                    tally.firstName(), tally.lastName(), List.copyOf(tally.subjects()),
                    overall, position, classSize));
        }
        return rows;
    }

    private record LearnerTally(Long learnerId, Long groupId, Long gradeId, String groupName, String gradeName,
                                String firstName, String lastName,
                                List<LearnerOverviewRow.SubjectAverage> subjects) {
    }

    private BigDecimal meanOfValues(List<BigDecimal> values) {
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal meanOf(List<PerformanceResponse.PerformanceRowDto> rows,
                               java.util.function.Function<PerformanceResponse.PerformanceRowDto, BigDecimal> extractor) {
        List<BigDecimal> values = rows.stream().map(extractor).filter(java.util.Objects::nonNull).toList();
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal round1(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }

    private int learnerCount(Long groupId) {
        return learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(groupId).size();
    }

    private List<AssessmentResponse> toResponses(List<Assessment> assessments) {
        if (assessments.isEmpty()) {
            return List.of();
        }
        List<Long> ids = assessments.stream().map(Assessment::getId).toList();
        Map<Long, List<AssessmentMark>> marksByAssessment = assessmentMarkRepository.findByAssessmentIdIn(ids).stream()
                .collect(java.util.stream.Collectors.groupingBy(m -> m.getAssessment().getId()));
        Map<Long, Integer> learnerCountByGroup = new LinkedHashMap<>();
        return assessments.stream()
                .sorted(Comparator.comparing(Assessment::getDueDate).reversed().thenComparing(Assessment::getId, Comparator.reverseOrder()))
                .map(a -> toResponse(a, marksByAssessment.getOrDefault(a.getId(), List.of()).size(),
                        learnerCountByGroup.computeIfAbsent(a.getGroup().getId(), this::learnerCount)))
                .toList();
    }

    private AssessmentResponse toResponse(Assessment assessment, int markedCount, int learnerCount) {
        BigDecimal averagePercent = null;
        if (markedCount > 0) {
            List<AssessmentMark> marks = assessmentMarkRepository.findByAssessmentId(assessment.getId());
            BigDecimal sum = marks.stream().map(AssessmentMark::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
            averagePercent = round1(sum.multiply(HUNDRED)
                    .divide(assessment.getMaxScore().multiply(BigDecimal.valueOf(marks.size())), 4, RoundingMode.HALF_UP));
        }
        return new AssessmentResponse(
                assessment.getId(),
                assessment.getGroup().getId(),
                assessment.getSubject().getId(),
                assessment.getSubject().getName(),
                assessment.getKind().name(),
                assessment.getCategory() == null ? null : assessment.getCategory().name(),
                assessment.getTitle(),
                assessment.getDescription(),
                assessment.getAssignedDate(),
                assessment.getDueDate(),
                assessment.getMaxScore(),
                markedCount,
                learnerCount,
                averagePercent);
    }

    private Assessment requireOwnedAssessment(Long id, Long accountId) {
        return assessmentRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(() -> new ApiException("Assessment not found", HttpStatus.NOT_FOUND));
    }

    private void requireTeachesSubject(Long profileId, Long groupId, Long subjectId) {
        if (!timetableEntryRepository.existsByTeacherProfileIdAndGroupIdAndSubjectId(profileId, groupId, subjectId)) {
            throw new ApiException("This teacher does not teach this subject in this class", HttpStatus.FORBIDDEN);
        }
    }

    private void requireValidDates(AssessmentRequest request, LocalDate assignedDate) {
        if (request.dueDate().isBefore(assignedDate)) {
            throw new ApiException("Due date cannot be before the assigned date", HttpStatus.BAD_REQUEST);
        }
    }

    private void requireWithinSchoolYear(Long accountId, LocalDate assignedDate, LocalDate today) {
        int year = today.getYear();
        LocalDate endOfYear = LocalDate.of(year, 12, 31);
        LocalDate lastTermEnd = termRepository.findByAccountIdAndYear(accountId, year, Sort.by("endDate"))
                .stream()
                .map(term -> term.getEndDate().toLocalDate())
                .max(Comparator.naturalOrder())
                .orElse(null);
        if (lastTermEnd == null || today.isBefore(lastTermEnd) || today.isEqual(lastTermEnd)) {
            return;
        }
        if (assignedDate.isAfter(lastTermEnd) || assignedDate.isAfter(endOfYear)) {
            throw new ApiException("All " + year + " school terms have ended. Assessments cannot be added "
                    + "with an effective date after " + lastTermEnd, HttpStatus.BAD_REQUEST);
        }
    }

    private AssessmentKind parseKind(String kind) {
        try {
            return AssessmentKind.valueOf(kind);
        } catch (IllegalArgumentException e) {
            throw new ApiException("Invalid assessment kind", HttpStatus.BAD_REQUEST);
        }
    }

    private AssessmentCategory parseCategory(AssessmentKind kind, String category) {
        if (kind != AssessmentKind.ASSIGNMENT || category == null || category.isBlank()) {
            return null;
        }
        try {
            return AssessmentCategory.valueOf(category);
        } catch (IllegalArgumentException e) {
            throw new ApiException("Invalid assessment category", HttpStatus.BAD_REQUEST);
        }
    }

    private Teacher requireAccessibleTeacher(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = teacherRepository.findByProfileId(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
        boolean isAdmin = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN;
        if (!isAdmin && !profileId.equals(caller.profileId())) {
            throw new ApiException("You can only access your own assessments", HttpStatus.FORBIDDEN);
        }
        return teacher;
    }
}
