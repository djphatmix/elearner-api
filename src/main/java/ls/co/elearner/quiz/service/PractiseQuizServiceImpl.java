package ls.co.elearner.quiz.service;

import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.knowledgebase.service.KnowledgeBaseService;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.quiz.dto.AttemptInProgressResponse;
import ls.co.elearner.quiz.dto.AttemptProgressRequest;
import ls.co.elearner.quiz.dto.AttemptResultQuestionResponse;
import ls.co.elearner.quiz.dto.AttemptResultResponse;
import ls.co.elearner.quiz.dto.AttemptStartResponse;
import ls.co.elearner.quiz.dto.DifficultyStatResponse;
import ls.co.elearner.quiz.dto.LearnerQuestionData;
import ls.co.elearner.quiz.dto.PractiseQuizRowResponse;
import ls.co.elearner.quiz.dto.PractiseQuizSetupRequest;
import ls.co.elearner.quiz.dto.PractiseSubjectResponse;
import ls.co.elearner.quiz.dto.QuizQuestionData;
import ls.co.elearner.quiz.entity.PractiseQuiz;
import ls.co.elearner.quiz.repository.PractiseQuizRepository;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.entity.SubjectTopic;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import ls.co.elearner.utils.IngestInputs;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PractiseQuizServiceImpl implements PractiseQuizService {

    private static final long MAX_QUESTION_MS = 60L * 60 * 1000;
    private static final int MAX_QUESTIONS = 30;
    private static final Set<Integer> QUESTION_COUNTS = Set.of(5, 10, 20, 30);
    private static final Set<String> DIFFICULTIES = Set.of("simple", "moderate", "advanced");
    private static final int MAX_TOPICS = 10;
    private static final int MAX_RETRIEVED_CHUNKS = 40;
    private static final String GENERAL_KNOWLEDGE_SYSTEM_PROMPT = QuizServiceImpl.QUIZ_WRITER_SYSTEM_PROMPT
            + "\n\nNo teacher material is available. Write questions from your general knowledge of the Lesotho "
            + "curriculum, pitched at the stated grade level and confined to the stated topics. "
            + "Do not refuse, and do not return an empty list.";

    private final LearnerRepository learnerRepository;
    private final SubjectRepository subjectRepository;
    private final PractiseQuizRepository practiseQuizRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AssessmentRepository assessmentRepository;
    private final KnowledgeBaseService knowledgeBaseService;
    private final ChatClient chatClient;

    public PractiseQuizServiceImpl(LearnerRepository learnerRepository,
                                   SubjectRepository subjectRepository,
                                   PractiseQuizRepository practiseQuizRepository,
                                   TimetableEntryRepository timetableEntryRepository,
                                   AssessmentRepository assessmentRepository,
                                   KnowledgeBaseService knowledgeBaseService,
                                   ChatClient.Builder chatClientBuilder) {
        this.learnerRepository = learnerRepository;
        this.subjectRepository = subjectRepository;
        this.practiseQuizRepository = practiseQuizRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.assessmentRepository = assessmentRepository;
        this.knowledgeBaseService = knowledgeBaseService;
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PractiseSubjectResponse> listSubjects(Long profileId) {
        Learner learner = requireLearner(profileId);
        Grade grade = gradeOf(learner);
        Set<Long> enrolled = enrolledSubjectIds(learner.getGroup());
        return subjectRepository.findByAccountIdOrderByCodeAsc(grade.getAccount().getId()).stream()
                .filter(subject -> enrolled.contains(subject.getId()))
                .filter(subject -> isEligible(subject, grade))
                .map(subject -> new PractiseSubjectResponse(subject.getId(), subject.getName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> listTopics(Long profileId, Long subjectId) {
        Grade grade = gradeOf(requireLearner(profileId));
        Subject subject = requireEligibleSubject(grade, subjectId);
        return topicNamesFor(subject, grade);
    }

    @Override
    @Transactional
    public AttemptStartResponse generate(Long profileId, PractiseQuizSetupRequest request) {
        Learner learner = requireLearner(profileId);
        Group group = learner.getGroup();
        Grade grade = gradeOf(learner);
        Subject subject = requireEligibleSubject(grade, request.subjectId());

        String difficulty = request.difficulty() == null ? "" : request.difficulty().trim().toLowerCase(Locale.ROOT);
        if (!DIFFICULTIES.contains(difficulty)) {
            throw new ApiException("Choose a difficulty: simple, moderate or advanced", HttpStatus.BAD_REQUEST);
        }
        if (!QUESTION_COUNTS.contains(request.questionCount())) {
            throw new ApiException("Choose 5, 10, 20 or 30 questions", HttpStatus.BAD_REQUEST);
        }
        int count = request.questionCount();

        List<String> available = topicNamesFor(subject, grade);
        List<String> topics = new ArrayList<>();
        String schoolId = schoolIdOf(grade);
        String gradeId = String.valueOf(grade.getId());
        String subjectId = String.valueOf(subject.getId());
        for (String raw : request.topics()) {
            String cleaned = IngestInputs.cleanTopicName(raw);
            String match = available.stream().filter(topic -> topic.equalsIgnoreCase(cleaned)).findFirst()
                    .orElseThrow(() -> new ApiException("Topic \"" + cleaned + "\" is not in this subject", HttpStatus.BAD_REQUEST));
            if (!topics.contains(match)) {
                topics.add(match);
            }
        }
        if (topics.size() > MAX_TOPICS) {
            throw new ApiException("Choose up to " + MAX_TOPICS + " topics", HttpStatus.BAD_REQUEST);
        }

        int perTopic = Math.max(5, MAX_RETRIEVED_CHUNKS / topics.size());
        Map<String, KnowledgeBaseService.KnowledgeChunk> chunks = new LinkedHashMap<>();
        for (String topic : topics) {
            for (KnowledgeBaseService.KnowledgeChunk chunk : knowledgeBaseService.retrieveForQuiz(schoolId, gradeId, subjectId, topic, perTopic)) {
                chunks.putIfAbsent(chunk.noteId(), chunk);
            }
        }
        boolean generalKnowledge = chunks.isEmpty();
        String userPrompt;
        if (generalKnowledge) {
            userPrompt = "No teacher study material has been uploaded for these topics. Write " + count
                    + " multiple choice questions from general knowledge of the Lesotho curriculum for "
                    + grade.getName() + " " + subject.getName() + ".\n"
                    + "Every question must be pitched at the level expected of " + grade.getName()
                    + " learners and must NOT be easier than that grade.\n"
                    + "Every question must be at the \"" + difficulty + "\" difficulty level.\n"
                    + "Topics (questions must stay strictly within these): " + String.join(", ", topics);
        } else {
            String material = chunks.values().stream()
                    .map(chunk -> "Source: " + chunk.title() + (chunk.topic() == null || chunk.topic().isBlank() ? "" : " (" + chunk.topic() + ")")
                            + "\n" + chunk.text())
                    .collect(Collectors.joining("\n\n---\n\n"));
            userPrompt = "Write " + count + " multiple choice questions for a learner practising on their own.\n"
                    + "Every question must be at the \"" + difficulty + "\" difficulty level.\n"
                    + "Topics: " + String.join(", ", topics) + "\n\nMaterial:\n" + material;
        }

        List<QuizQuestionData> questions = chatClient.prompt()
                .system(generalKnowledge ? GENERAL_KNOWLEDGE_SYSTEM_PROMPT : QuizServiceImpl.QUIZ_WRITER_SYSTEM_PROMPT)
                .user(userPrompt)
                .call()
                .entity(new ParameterizedTypeReference<List<QuizQuestionData>>() {
                });
        if (questions == null || questions.isEmpty()) {
            throw new ApiException("The service did not return any usable questions. Try again.", HttpStatus.BAD_GATEWAY);
        }
        List<QuizQuestionData> valid;
        try {
            valid = new ArrayList<>(QuizServiceImpl.cleanQuestions(questions, MAX_QUESTIONS));
        } catch (ApiException invalidQuestionException) {
            throw new ApiException("The service returned an invalid question (" + invalidQuestionException.getMessage()
                    + "). Try again.", HttpStatus.BAD_GATEWAY);
        }
        if (valid.size() > count) {
            valid = new ArrayList<>(valid.subList(0, count));
        }

        Instant now = Instant.now();
        PractiseQuiz practise = new PractiseQuiz();
        practise.setLearner(learner);
        practise.setGroup(group);
        practise.setGrade(grade);
        practise.setSubject(subject);
        practise.setTopics(topics);
        practise.setDifficulty(difficulty);
        practise.setQuestionCount(valid.size());
        practise.setStartedAt(now);
        practise.setUpdatedAt(now);
        practise.setCurrentIndex(0);
        practise.setAnswers(new ArrayList<>(Collections.nCopies(valid.size(), null)));
        practise.setDurationsMs(new ArrayList<>(Collections.nCopies(valid.size(), 0L)));
        practise.setQuestions(valid);
        return new AttemptStartResponse(practiseQuizRepository.save(practise).getId(), generalKnowledge, grade.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PractiseQuizRowResponse> listMine(Long profileId) {
        Learner learner = requireLearner(profileId);
        return practiseQuizRepository.findByLearnerIdOrderByStartedAtDesc(learner.getId()).stream()
                .map(practise -> new PractiseQuizRowResponse(practise.getId(), practise.getSubject().getName(),
                        practise.getTopics(), practise.getDifficulty(), practise.getQuestionCount(),
                        practise.getStartedAt().toString(),
                        practise.getCompletedAt() == null ? null : practise.getCompletedAt().toString(),
                        practise.getCompletedAt() == null ? null : scoreOf(practise).percent(),
                        practise.getCompletedAt() != null && practise.getResultsViewedAt() == null,
                        practise.getCompletedAt() == null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Object getAttempt(Long profileId, Long practiseQuizId) {
        PractiseQuiz practise = requireOwn(requireLearner(profileId), practiseQuizId);
        if (practise.getCompletedAt() != null) {
            if (practise.getResultsViewedAt() == null) {
                practise.setResultsViewedAt(Instant.now());
            }
            return resultOf(practise);
        }
        List<LearnerQuestionData> questions = practise.getQuestions().stream()
                .map(q -> new LearnerQuestionData(q.text(), q.options(), q.difficulty()))
                .toList();
        return new AttemptInProgressResponse("IN_PROGRESS", practise.getId(), null, practise.getGrade().getName(),
                practise.getSubject().getName(), String.join(", ", practise.getTopics()), practise.getStartedAt().toString(),
                questions, practise.getCurrentIndex(), practise.getAnswers(), practise.getDurationsMs());
    }

    @Override
    @Transactional
    public AttemptStartResponse retake(Long profileId, Long practiseQuizId) {
        Learner learner = requireLearner(profileId);
        learnerRepository.findByIdForUpdate(learner.getId());
        PractiseQuiz source = requireOwn(learner, practiseQuizId);
        if (practiseQuizRepository.existsByLearnerIdAndCompletedAtIsNull(learner.getId())) {
            throw new ApiException("You already have a quiz in progress. Finish it before starting another.", HttpStatus.CONFLICT);
        }
        if (source.getCompletedAt() == null) {
            throw new ApiException("Finish this quiz before retaking it", HttpStatus.BAD_REQUEST);
        }
        if (source.getResultsViewedAt() != null) {
            throw new ApiException("You have already viewed the results, so this quiz cannot be retaken", HttpStatus.CONFLICT);
        }
        Instant now = Instant.now();
        PractiseQuiz retake = new PractiseQuiz();
        retake.setLearner(source.getLearner());
        retake.setGroup(source.getGroup());
        retake.setGrade(source.getGrade());
        retake.setSubject(source.getSubject());
        retake.setTopics(new ArrayList<>(source.getTopics()));
        retake.setDifficulty(source.getDifficulty());
        retake.setQuestionCount(source.getQuestionCount());
        retake.setStartedAt(now);
        retake.setUpdatedAt(now);
        retake.setCurrentIndex(0);
        retake.setAnswers(new ArrayList<>(Collections.nCopies(source.getQuestions().size(), null)));
        retake.setDurationsMs(new ArrayList<>(Collections.nCopies(source.getQuestions().size(), 0L)));
        retake.setQuestions(new ArrayList<>(source.getQuestions()));
        return new AttemptStartResponse(practiseQuizRepository.save(retake).getId());
    }

    @Override
    @Transactional
    public void saveProgress(Long profileId, Long practiseQuizId, AttemptProgressRequest request) {
        PractiseQuiz practise = requireOwn(requireLearner(profileId), practiseQuizId);
        if (practise.getCompletedAt() != null) {
            throw new ApiException("This quiz has already been submitted", HttpStatus.BAD_REQUEST);
        }
        applyProgress(practise, request);
        practiseQuizRepository.save(practise);
    }

    @Override
    @Transactional
    public AttemptResultResponse submit(Long profileId, Long practiseQuizId, AttemptProgressRequest request) {
        PractiseQuiz practise = requireOwn(requireLearner(profileId), practiseQuizId);
        if (practise.getCompletedAt() != null) {
            throw new ApiException("This quiz has already been submitted", HttpStatus.BAD_REQUEST);
        }
        applyProgress(practise, request);
        practise.setCompletedAt(practise.getUpdatedAt());
        practiseQuizRepository.save(practise);
        return resultOf(practise);
    }

    // ------------------------------------------------------------------ helpers

    private Learner requireLearner(Long profileId) {
        return learnerRepository.findByProfileId(profileId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
    }

    private static Grade gradeOf(Learner learner) {
        if (learner.getGroup() == null) {
            throw new ApiException("You are not in a class yet, so practice quizzes are not available", HttpStatus.BAD_REQUEST);
        }
        return learner.getGroup().getGrade();
    }

    private static String schoolIdOf(Grade grade) {
        return String.valueOf(grade.getAccount().getId());
    }

    private static boolean isEligible(Subject subject, Grade grade) {
        return subject.getEligibleGrades().stream().anyMatch(eligible -> eligible.getId().equals(grade.getId()));
    }

    private Set<Long> enrolledSubjectIds(Group group) {
        Set<Long> ids = new java.util.HashSet<>();
        timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(group.getId())
                .forEach(entry -> ids.add(entry.getSubject().getId()));
        assessmentRepository.findByGroupIdOrderByDueDateAscIdAsc(group.getId())
                .forEach(assessment -> ids.add(assessment.getSubject().getId()));
        return ids;
    }

    private List<String> topicNamesFor(Subject subject, Grade grade) {
        return subject.getTopics().stream()
                .filter(topic -> topic.getGrade() != null && grade.getId().equals(topic.getGrade().getId()))
                .map(SubjectTopic::getName)
                .sorted()
                .toList();
    }

    private Subject requireEligibleSubject(Grade grade, Long subjectId) {
        Subject subject = subjectRepository.findByIdAndAccountId(subjectId, grade.getAccount().getId())
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        if (!isEligible(subject, grade)) {
            throw new ApiException("Subject not found", HttpStatus.NOT_FOUND);
        }
        return subject;
    }

    private PractiseQuiz requireOwn(Learner learner, Long practiseQuizId) {
        return practiseQuizRepository.findByIdAndLearnerId(practiseQuizId, learner.getId())
                .orElseThrow(() -> new ApiException("Practice quiz not found", HttpStatus.NOT_FOUND));
    }

    private static QuizServiceImpl.Score scoreOf(PractiseQuiz practise) {
        return QuizServiceImpl.scoreAnswers(practise.getQuestions(), practise.getAnswers(), practise.getDurationsMs());
    }

    /** Checks what the screen sent and writes it into the quiz. A question's time can only grow, never shrink. */
    private static void applyProgress(PractiseQuiz practise, AttemptProgressRequest progress) {
        int n = practise.getQuestions().size();
        if (progress == null || progress.answers() == null || progress.durationsMs() == null) {
            throw new ApiException("Nothing to save", HttpStatus.BAD_REQUEST);
        }
        if (progress.answers().size() != n || progress.durationsMs().size() != n) {
            throw new ApiException("The answers do not match the quiz", HttpStatus.BAD_REQUEST);
        }
        for (Integer answer : progress.answers()) {
            if (answer != null && (answer < 0 || answer >= QuizAttemptServiceImpl.OPTIONS)) {
                throw new ApiException("An answer is not one of the options", HttpStatus.BAD_REQUEST);
            }
        }
        practise.setAnswers(new ArrayList<>(progress.answers()));
        List<Long> durations = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Long sentMs = progress.durationsMs().get(i);
            long sent = sentMs != null && sentMs > 0 ? Math.min(sentMs, MAX_QUESTION_MS) : 0;
            long existing = i < practise.getDurationsMs().size() && practise.getDurationsMs().get(i) != null
                    ? practise.getDurationsMs().get(i) : 0;
            durations.add(Math.max(existing, sent));
        }
        practise.setDurationsMs(durations);
        practise.setCurrentIndex(Math.min(Math.max(progress.currentIndex(), 0), Math.max(n - 1, 0)));
        practise.setUpdatedAt(Instant.now());
    }

    private AttemptResultResponse resultOf(PractiseQuiz practise) {
        QuizServiceImpl.Score score = scoreOf(practise);
        List<QuizQuestionData> questions = practise.getQuestions();
        List<Integer> answers = practise.getAnswers();
        List<Long> durations = practise.getDurationsMs();
        List<AttemptResultQuestionResponse> rows = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestionData question = questions.get(i);
            Integer chosen = i < answers.size() ? answers.get(i) : null;
            long durationMs = i < durations.size() && durations.get(i) != null ? durations.get(i) : 0;
            rows.add(new AttemptResultQuestionResponse(i + 1, question.text(), question.options(),
                    question.difficulty(), chosen, question.correctIndex(), question.correctIndex().equals(chosen),
                    durationMs, question.explanation()));
        }
        AttemptResultResponse.Slowest slowest = null;
        for (AttemptResultQuestionResponse row : rows) {
            if (slowest == null || row.durationMs() > slowest.durationMs()) {
                slowest = new AttemptResultResponse.Slowest(row.number(), row.durationMs());
            }
        }
        List<DifficultyStatResponse> byDifficulty = QuizAttemptServiceImpl.DIFFICULTY_ORDER.stream()
                .map(difficulty -> {
                    List<AttemptResultQuestionResponse> group = rows.stream()
                            .filter(row -> difficulty.equals(row.difficulty())).toList();
                    if (group.isEmpty()) {
                        return null;
                    }
                    long correct = group.stream().filter(AttemptResultQuestionResponse::isCorrect).count();
                    long averageMs = Math.round(group.stream().mapToLong(AttemptResultQuestionResponse::durationMs).average().orElse(0));
                    return new DifficultyStatResponse(difficulty, (int) correct, group.size(), averageMs);
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Instant completedAt = practise.getCompletedAt() != null ? practise.getCompletedAt() : practise.getUpdatedAt();
        return new AttemptResultResponse("COMPLETED", practise.getId(), null, practise.getGrade().getName(),
                practise.getSubject().getName(), String.join(", ", practise.getTopics()), 1,
                practise.getStartedAt().toString(), completedAt.toString(), score.correct(), score.answered(),
                score.total(), score.percent(), score.totalMs(), score.averageMs(), slowest, byDifficulty, rows,
                practise.getResultsViewedAt() == null);
    }
}
