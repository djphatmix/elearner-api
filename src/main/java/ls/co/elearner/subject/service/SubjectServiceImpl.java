package ls.co.elearner.subject.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.subject.dto.CreateSubjectRequest;
import ls.co.elearner.subject.dto.SubjectResponse;
import ls.co.elearner.subject.dto.SubjectTopicUsage;
import ls.co.elearner.subject.dto.SubjectTopicsResponse;
import ls.co.elearner.subject.dto.SubjectWeightingRequest;
import ls.co.elearner.subject.dto.UpdateSubjectRequest;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.entity.SubjectTopic;
import ls.co.elearner.subject.mapper.SubjectMapper;
import ls.co.elearner.subject.repository.SubjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class SubjectServiceImpl implements SubjectService {

    private static final int MAX_TOPICS = 100;
    private static final BigDecimal WEIGHTING_TOTAL = new BigDecimal("100");
    private static final int MAX_TOPIC_LENGTH = 80;

    private final SubjectRepository subjectRepository;
    private final GradeRepository gradeRepository;
    private final AccountService accountService;

    public SubjectServiceImpl(SubjectRepository subjectRepository,
                              GradeRepository gradeRepository,
                              AccountService accountService) {
        this.subjectRepository = subjectRepository;
        this.gradeRepository = gradeRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional
    public SubjectResponse createSubject(CreateSubjectRequest request) {
        Account account = accountService.getAccount(request.accountId());
        if (subjectRepository.existsByAccountIdAndCode(account.getId(), request.code())) {
            throw conflict(request.code());
        }

        Subject subject = SubjectMapper.toSubject(account);
        List<Long> gradeIds = request.gradeIds();
        if (gradeIds == null || gradeIds.isEmpty()) {
            gradeIds = gradeRepository.findByAccountIdOrderByNameAsc(account.getId()).stream()
                    .map(Grade::getId)
                    .toList();
        }
        apply(subject, request.code(), request.name(), request.description(),
                gradeIds, request.topics(), request.weighting());
        return SubjectMapper.toSubjectResponse(subjectRepository.save(subject));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponse> listSubjects(Long accountId) {
        return subjectRepository.findByAccountIdOrderByCodeAsc(accountId).stream()
                .map(SubjectMapper::toSubjectResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectResponse getSubject(Long accountId, Long subjectId) {
        return SubjectMapper.toSubjectResponse(findSubject(accountId, subjectId));
    }

    @Override
    @Transactional
    public SubjectResponse updateSubject(Long accountId, Long subjectId, UpdateSubjectRequest request) {
        Subject subject = findSubject(accountId, subjectId);
        if (!request.code().equals(subject.getCode())
                && subjectRepository.existsByAccountIdAndCode(subject.getAccount().getId(), request.code())) {
            throw conflict(request.code());
        }
        apply(subject, request.code(), request.name(), request.description(),
                request.gradeIds(), request.topics(), request.weighting());
        return SubjectMapper.toSubjectResponse(subject);
    }

    @Override
    @Transactional
    public SubjectResponse updateWeighting(Long accountId, Long subjectId, SubjectWeightingRequest request) {
        Subject subject = findSubject(accountId, subjectId);
        applyWeighting(subject, request);
        return SubjectMapper.toSubjectResponse(subjectRepository.save(subject));
    }

    @Override
    @Transactional
    public void deleteSubject(Long accountId, Long subjectId) {
        subjectRepository.delete(findSubject(accountId, subjectId));
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectTopicsResponse getSubjectTopics(Long accountId, Long subjectId, Long gradeId) {
        Subject subject = findSubject(accountId, subjectId);
        List<SubjectTopicUsage> topics = subject.getTopics().stream()
                .filter(topic -> gradeId == null
                        || (topic.getGrade() != null && gradeId.equals(topic.getGrade().getId())))
                .sorted(Comparator.comparing(SubjectTopic::getName))
                .map(topic -> new SubjectTopicUsage(
                        topic.getName(),
                        0,
                        topic.getGrade() == null ? null : topic.getGrade().getId(),
                        topic.getGrade() == null ? null : topic.getGrade().getName()))
                .toList();
        return new SubjectTopicsResponse(SubjectMapper.toSubjectResponse(subject), topics);
    }

    @Override
    @Transactional
    public SubjectTopicUsage addGradeTopic(Long accountId, Long subjectId, Long gradeId, String name) {
        Subject subject = findSubject(accountId, subjectId);
        Grade grade = gradeRepository.findById(gradeId)
                .filter(found -> found.getAccount().getId().equals(accountId))
                .orElseThrow(() -> new ApiException("Grade with id " + gradeId + " not found", HttpStatus.NOT_FOUND));
        String cleaned = cleanTopic(name);
        String key = cleaned.toLowerCase(Locale.ROOT);
        boolean duplicate = subject.getTopics().stream()
                .filter(topic -> topic.getGrade() == null || grade.getId().equals(topic.getGrade().getId()))
                .anyMatch(topic -> topic.getName().toLowerCase(Locale.ROOT).equals(key));
        if (duplicate) {
            throw new ApiException("Topic " + cleaned + " already exists for this subject and grade", HttpStatus.CONFLICT);
        }
        if (subject.getTopics().size() >= MAX_TOPICS) {
            throw new ApiException("A subject can have at most " + MAX_TOPICS + " topics", HttpStatus.BAD_REQUEST);
        }
        SubjectTopic topic = SubjectMapper.toTopic(subject, cleaned);
        topic.setGrade(grade);
        subject.getTopics().add(topic);
        subjectRepository.save(subject);
        return new SubjectTopicUsage(cleaned, 0, grade.getId(), grade.getName());
    }

    private void apply(Subject subject, String code, String name, String description,
                       List<Long> gradeIds, List<String> topics, SubjectWeightingRequest weighting) {
        subject.setCode(code);
        subject.setName(name);
        subject.setDescription(description);
        subject.setEligibleGrades(resolveGrades(subject, gradeIds));
        applyTopics(subject, topics);
        applyWeighting(subject, weighting);
    }

    private List<Grade> resolveGrades(Subject subject, List<Long> gradeIds) {
        if (gradeIds == null || gradeIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> requested = new HashSet<>(gradeIds);
        List<Grade> grades = gradeRepository.findAllById(requested);
        if (grades.size() != requested.size()) {
            throw new ApiException("One or more grades were not found", HttpStatus.NOT_FOUND);
        }
        Long accountId = subject.getAccount().getId();
        if (grades.stream().anyMatch(grade -> !grade.getAccount().getId().equals(accountId))) {
            throw new ApiException("Grades must belong to the same account as the subject", HttpStatus.BAD_REQUEST);
        }
        return new ArrayList<>(grades);
    }

    private void applyTopics(Subject subject, List<String> topics) {
        Map<String, String> wanted = new LinkedHashMap<>();
        if (topics != null) {
            for (String raw : topics) {
                String cleaned = cleanTopic(raw);
                wanted.putIfAbsent(cleaned.toLowerCase(Locale.ROOT), cleaned);
            }
        }
        if (wanted.size() > MAX_TOPICS) {
            throw new ApiException("A subject can have at most " + MAX_TOPICS + " topics", HttpStatus.BAD_REQUEST);
        }
        // Grade-scoped topics are not part of the admin's list, so they are kept.
        // Existing admin-level rows that are still wanted are reused, not re-inserted: inserting them again
        // would hit the unique index because Hibernate runs inserts before the orphan deletes on flush.
        Set<String> existing = new HashSet<>();
        subject.getTopics().removeIf(topic -> topic.getGrade() == null
                && !wanted.containsKey(topic.getName().toLowerCase(Locale.ROOT)));
        subject.getTopics().stream()
                .filter(topic -> topic.getGrade() == null)
                .forEach(topic -> existing.add(topic.getName().toLowerCase(Locale.ROOT)));
        wanted.forEach((key, name) -> {
            if (!existing.contains(key)) {
                subject.getTopics().add(SubjectMapper.toTopic(subject, name));
            }
        });
    }

    private void applyWeighting(Subject subject, SubjectWeightingRequest weighting) {
        validateWeighting(weighting);
        if (weighting == null || allWeightsMissing(weighting)) {
            subject.setAssignmentWeight(null);
            subject.setTestWeight(null);
            subject.setExamWeight(null);
            subject.setQuizWeight(null);
            return;
        }
        subject.setAssignmentWeight(weighting.assignment());
        subject.setTestWeight(weighting.test());
        subject.setExamWeight(weighting.exam());
        subject.setQuizWeight(weighting.quiz());
    }

    private void validateWeighting(SubjectWeightingRequest weighting) {
        if (weighting == null || allWeightsMissing(weighting)) {
            return;
        }
        if (weighting.assignment() == null || weighting.test() == null
                || weighting.exam() == null || weighting.quiz() == null) {
            return;
        }
        BigDecimal total = weighting.assignment().add(weighting.test())
                .add(weighting.exam()).add(weighting.quiz());
        if (total.compareTo(WEIGHTING_TOTAL) != 0) {
            throw new ApiException("Weighting must total 100 but was " + total.stripTrailingZeros().toPlainString(),
                    HttpStatus.BAD_REQUEST);
        }
    }

    private boolean allWeightsMissing(SubjectWeightingRequest weighting) {
        return weighting.assignment() == null && weighting.test() == null
                && weighting.exam() == null && weighting.quiz() == null;
    }

    private Subject findSubject(Long accountId, Long subjectId) {
        return subjectRepository.findByIdAndAccountId(subjectId, accountId)
                .orElseThrow(() -> new ApiException("Subject with id " + subjectId + " not found", HttpStatus.NOT_FOUND));
    }

    private ApiException conflict(String code) {
        return new ApiException("Subject with code " + code + " already exists", HttpStatus.CONFLICT);
    }

    private String cleanTopic(String raw) {
        String cleaned = raw == null ? "" : raw.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
        if (cleaned.isEmpty() || cleaned.length() > MAX_TOPIC_LENGTH) {
            throw new ApiException("Topic names must be 1 to " + MAX_TOPIC_LENGTH + " characters", HttpStatus.BAD_REQUEST);
        }
        return cleaned;
    }
}
