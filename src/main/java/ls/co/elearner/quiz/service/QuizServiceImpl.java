package ls.co.elearner.quiz.service;

import ls.co.elearner.assessment.service.QuizAssessmentSync;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.knowledgebase.service.KnowledgeBaseService;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.quiz.dto.GenerateQuizRequest;
import ls.co.elearner.quiz.dto.GenerateQuizResponse;
import ls.co.elearner.quiz.dto.PublishQuizRequest;
import ls.co.elearner.quiz.dto.QuizPublicationInfoResponse;
import ls.co.elearner.quiz.dto.QuizQuestionData;
import ls.co.elearner.quiz.dto.QuizResultsLearnerResponse;
import ls.co.elearner.quiz.dto.QuizResultsQuestionResponse;
import ls.co.elearner.quiz.dto.QuizResultsResponse;
import ls.co.elearner.quiz.dto.QuizRowResponse;
import ls.co.elearner.quiz.dto.QuizScopeResponse;
import ls.co.elearner.quiz.dto.SaveQuizRequest;
import ls.co.elearner.quiz.dto.UpdateQuizRequest;
import ls.co.elearner.quiz.entity.Quiz;
import ls.co.elearner.quiz.entity.QuizAttempt;
import ls.co.elearner.quiz.entity.QuizPublication;
import ls.co.elearner.quiz.repository.QuizAttemptRepository;
import ls.co.elearner.quiz.repository.QuizPublicationRepository;
import ls.co.elearner.quiz.repository.QuizRepository;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.entity.SubjectTopic;
import ls.co.elearner.teacher.service.TeacherService;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.utils.IngestInputs;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Quiz Setup, the teacher's side. See {@link QuizService} for the business rules this implements; every
 * number and message below is the one the teacher's screen has always shown.
 */
@Service
public class QuizServiceImpl implements QuizService {

    private static final int MAX_QUESTIONS = 20;
    private static final int MAX_QUESTION_TEXT = 500;
    private static final int MAX_OPTION_TEXT = 300;
    private static final int MAX_EXPLANATION = 500;
    private static final int OPTIONS = 4;
    private static final Set<String> DIFFICULTIES = Set.of("simple", "moderate", "advanced");
    private static final int MAX_QUIZ_QUESTIONS = 20;
    private static final int MAX_RETRIEVED_CHUNKS = 40;
    private static final double SLOW_FACTOR = 1.5;
    private static final int SLOW_MIN_LEARNERS = 3;

    static final String QUIZ_WRITER_SYSTEM_PROMPT = """
            # ROLE: QUIZ WRITER

            You write multiple choice questions for a school quiz, based only on the class material given to you.

            Rules:
            - Every question must have exactly 4 answer options, all different from each other, with exactly one correct answer.
            - Base every question strictly on the supplied material. Never invent facts that are not in it.
            - Do not write a question that repeats, or is a close rephrasing of, any question listed as already used.
            - Rate each question's difficulty as one of "simple", "moderate" or "advanced".
            - Write a short explanation (one or two sentences) of why the correct answer is correct.
            - Reply with questions only; write fewer than asked if the material does not support more good ones.

            Output format:
            - Reply with a bare JSON array of question objects, e.g. [{"text": "...", "options": ["...", "...", "...", "..."], "correctIndex": 0, "difficulty": "simple", "explanation": "..."}].
            - Do NOT return a JSON Schema, a schema definition, or any wrapper object. Return the actual questions only.
            """;

    private final QuizRepository quizRepository;
    private final QuizPublicationRepository quizPublicationRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final GroupRepository groupRepository;
    private final LearnerRepository learnerRepository;
    private final ProfileRepository profileRepository;
    private final TeacherService teacherService;
    private final KnowledgeBaseService knowledgeBaseService;
    private final QuizAssessmentSync quizAssessmentSync;
    private final ChatClient chatClient;

    public QuizServiceImpl(QuizRepository quizRepository,
                           QuizPublicationRepository quizPublicationRepository,
                           QuizAttemptRepository quizAttemptRepository,
                           GroupRepository groupRepository,
                           LearnerRepository learnerRepository,
                           ProfileRepository profileRepository,
                           TeacherService teacherService,
                           KnowledgeBaseService knowledgeBaseService,
                           QuizAssessmentSync quizAssessmentSync,
                           ChatClient.Builder chatClientBuilder) {
        this.quizRepository = quizRepository;
        this.quizPublicationRepository = quizPublicationRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.groupRepository = groupRepository;
        this.learnerRepository = learnerRepository;
        this.profileRepository = profileRepository;
        this.teacherService = teacherService;
        this.knowledgeBaseService = knowledgeBaseService;
        this.quizAssessmentSync = quizAssessmentSync;
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuizScopeResponse> listScopes(Long profileId, AuthenticatedUser caller) {
        return teachingPairs(profileId, caller).stream()
                .map(entry -> new QuizScopeResponse(entry.getGroup().getGrade().getId(), entry.getGroup().getGrade().getName(),
                        entry.getSubject().getId(), entry.getSubject().getName()))
                .collect(Collectors.toMap(s -> s.gradeId() + "|" + s.subjectId(), s -> s, (a, b) -> a, LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparing(QuizScopeResponse::gradeName).thenComparing(QuizScopeResponse::subjectName))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> listTopics(Long profileId, AuthenticatedUser caller, Long gradeId, Long subjectId) {
        requireTeachesGradeSubject(profileId, caller, gradeId, subjectId);
        return subjectOf(profileId, caller, subjectId).getTopics().stream()
                .filter(topic -> topic.getGrade() != null && gradeId.equals(topic.getGrade().getId()))
                .map(SubjectTopic::getName)
                .sorted()
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuizRowResponse> listQuizzes(Long profileId, AuthenticatedUser caller) {
        Set<String> pairs = teachingPairs(profileId, caller).stream()
                .map(entry -> entry.getGroup().getGrade().getId() + "|" + entry.getSubject().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Quiz> quizzes = new ArrayList<>();
        for (String pair : pairs) {
            String[] parts = pair.split("\\|");
            quizzes.addAll(quizRepository.findByGradeIdAndSubjectIdOrderByTopicAsc(Long.valueOf(parts[0]), Long.valueOf(parts[1])));
        }
        return quizzes.stream()
                .sorted(Comparator.comparing(Quiz::getCreatedAt).reversed())
                .map(quiz -> toRow(quiz, profileId))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public QuizRowResponse getQuiz(Long profileId, AuthenticatedUser caller, Long quizId) {
        Quiz quiz = requireQuiz(quizId);
        requireTeachesGradeSubject(profileId, caller, quiz.getGrade().getId(), quiz.getSubject().getId());
        return toRow(quiz, profileId);
    }

    @Override
    @Transactional(readOnly = true)
    public GenerateQuizResponse generateQuestions(Long profileId, AuthenticatedUser caller, GenerateQuizRequest request) {
        Grade grade = requireTeachesGradeSubject(profileId, caller, request.gradeId(), request.subjectId());
        String topic = request.topic() == null || request.topic().isBlank() ? null : IngestInputs.cleanTopicName(request.topic());
        int count = Math.max(1, Math.min(request.count(), MAX_QUIZ_QUESTIONS));

        List<KnowledgeBaseService.KnowledgeChunk> chunks = knowledgeBaseService.retrieveForQuiz(
                schoolIdOf(grade), String.valueOf(request.gradeId()), String.valueOf(request.subjectId()), topic, MAX_RETRIEVED_CHUNKS);
        if (chunks.isEmpty()) {
            throw new ApiException("Nothing has been ingested yet for this topic", HttpStatus.BAD_REQUEST);
        }

        String material = chunks.stream()
                .map(chunk -> "Source: " + chunk.title() + (chunk.topic() == null || chunk.topic().isBlank() ? "" : " (" + chunk.topic() + ")")
                        + "\n" + chunk.text())
                .collect(Collectors.joining("\n\n---\n\n"));
        List<String> avoid = request.avoid() == null ? List.of() : request.avoid();
        String avoidList = avoid.isEmpty() ? "None." : avoid.stream().collect(Collectors.joining("\n- ", "- ", ""));

        String userPrompt = "Write " + count + " multiple choice questions from the material below.\n\n"
                + "Questions already used (do not repeat these):\n" + avoidList
                + "\n\nMaterial:\n" + material;

        List<QuizQuestionData> questions = chatClient.prompt()
                .system(QUIZ_WRITER_SYSTEM_PROMPT)
                .user(userPrompt)
                .call()
                .entity(new ParameterizedTypeReference<List<QuizQuestionData>>() {
                });
        if (questions == null || questions.isEmpty()) {
            throw new ApiException("The service did not return any usable questions. Try again.", HttpStatus.BAD_GATEWAY);
        }
        List<QuizQuestionData> validQuestions;
        try {
            validQuestions = cleanQuestions(questions);
        } catch (ApiException invalidQuestionException) {
            throw new ApiException("The service returned an invalid question (" + invalidQuestionException.getMessage()
                    + "). Try again.", HttpStatus.BAD_GATEWAY);
        }

        List<String> sources = chunks.stream().map(KnowledgeBaseService.KnowledgeChunk::title)
                .filter(title -> title != null && !title.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new)).stream().toList();
        return new GenerateQuizResponse(validQuestions, sources);
    }

    @Override
    @Transactional
    public QuizRowResponse saveQuiz(Long profileId, AuthenticatedUser caller, SaveQuizRequest request) {
        Grade grade = requireTeachesGradeSubject(profileId, caller, request.gradeId(), request.subjectId());
        List<QuizQuestionData> questions = cleanQuestions(request.questions());

        Quiz quiz = new Quiz();
        quiz.setGrade(grade);
        quiz.setSubject(subjectOf(profileId, caller, request.subjectId()));
        quiz.setTopic(IngestInputs.cleanTopicName(request.topic()));
        quiz.setQuestions(questions);
        quiz.setRevision(0);
        quiz.setAuthor(profileOf(profileId));
        quiz = quizRepository.save(quiz);
        return toRow(quiz, profileId);
    }

    @Override
    @Transactional
    public QuizRowResponse updateQuiz(Long profileId, AuthenticatedUser caller, Long quizId, UpdateQuizRequest request) {
        Quiz quiz = requireQuiz(quizId);
        requireTeachesGradeSubject(profileId, caller, quiz.getGrade().getId(), quiz.getSubject().getId());
        List<QuizQuestionData> cleaned = cleanQuestions(request.questions());
        if (request.topic() != null) {
            quiz.setTopic(IngestInputs.cleanTopicName(request.topic()));
        }
        if (request.gradeId() != null && request.subjectId() != null
                && (!request.gradeId().equals(quiz.getGrade().getId()) || !request.subjectId().equals(quiz.getSubject().getId()))) {
            Grade grade = requireTeachesGradeSubject(profileId, caller, request.gradeId(), request.subjectId());
            quiz.setGrade(grade);
            quiz.setSubject(subjectOf(profileId, caller, request.subjectId()));
            // Classes of the old grade no longer apply, so the quiz goes back to draft.
            quizPublicationRepository.deleteByQuizId(quizId);
            quizAssessmentSync.removeAllForQuiz(quizId);
        }

        // Attempts in progress keep seeing the questions they were already given.
        for (QuizAttempt attempt : quizAttemptRepository.findByQuizId(quizId)) {
            if (attempt.getQuestions() == null) {
                attempt.setQuestions(new ArrayList<>(quiz.getQuestions()));
                attempt.setRevision(quiz.getRevision());
            }
        }
        if (request.allowMultipleAttempts() != null) {
            quiz.setAllowMultipleAttempts(request.allowMultipleAttempts());
        }
        quiz.setQuestions(cleaned);
        quiz.setRevision(quiz.getRevision() + 1);
        quiz = quizRepository.save(quiz);
        return toRow(quiz, profileId);
    }

    @Override
    @Transactional
    public void deleteQuiz(Long profileId, AuthenticatedUser caller, Long quizId) {
        Quiz quiz = requireQuiz(quizId);
        requireTeachesGradeSubject(profileId, caller, quiz.getGrade().getId(), quiz.getSubject().getId());
        if (!quiz.getAuthor().getId().equals(profileId)) {
            throw new ApiException("You can only delete quizzes you saved", HttpStatus.FORBIDDEN);
        }
        quizPublicationRepository.deleteByQuizId(quizId);
        quizRepository.delete(quiz);
    }

    @Override
    @Transactional
    public QuizRowResponse publishQuiz(Long profileId, AuthenticatedUser caller, Long quizId, PublishQuizRequest request) {
        Quiz quiz = requireQuiz(quizId);
        requireTeachesGradeSubject(profileId, caller, quiz.getGrade().getId(), quiz.getSubject().getId());
        List<Long> chosen = request.classIds() == null ? List.of() : request.classIds().stream().distinct().toList();
        if (chosen.isEmpty()) {
            throw new ApiException("Choose at least one class", HttpStatus.BAD_REQUEST);
        }
        for (Long classId : chosen) {
            groupRepository.findByIdAndGradeId(classId, quiz.getGrade().getId())
                    .orElseThrow(() -> new ApiException("A quiz can only be published to classes of its own grade", HttpStatus.BAD_REQUEST));
        }

        QuizPublication publication = quizPublicationRepository.findByQuizId(quizId).orElseGet(() -> {
            QuizPublication created = new QuizPublication();
            created.setQuiz(quiz);
            return created;
        });
        publication.setGroupIds(new HashSet<>(chosen));
        Profile publisher = profileOf(profileId);
        publication.setPublishedBy(publisher);
        publication.setPublishedAt(Instant.now());
        quizPublicationRepository.save(publication);
        quizAssessmentSync.syncPublication(publication, publisher.getAccount().getId());
        return toRow(quiz, profileId);
    }

    @Override
    @Transactional
    public QuizRowResponse unpublishQuiz(Long profileId, AuthenticatedUser caller, Long quizId) {
        Quiz quiz = requireQuiz(quizId);
        requireTeachesGradeSubject(profileId, caller, quiz.getGrade().getId(), quiz.getSubject().getId());
        quizPublicationRepository.deleteByQuizId(quizId);
        quizAssessmentSync.removeAllForQuiz(quizId);
        return toRow(quiz, profileId);
    }

    @Override
    @Transactional(readOnly = true)
    public QuizResultsResponse getResults(Long profileId, AuthenticatedUser caller, Long quizId) {
        Quiz quiz = requireQuiz(quizId);
        requireTeachesGradeSubject(profileId, caller, quiz.getGrade().getId(), quiz.getSubject().getId());
        QuizPublication publication = quizPublicationRepository.findByQuizId(quizId).orElse(null);
        List<QuizAttempt> attempts = quizAttemptRepository.findByQuizId(quizId);

        Set<Long> learnerIds = attempts.stream().map(a -> a.getLearner().getId()).collect(Collectors.toCollection(LinkedHashSet::new));
        if (publication != null) {
            for (Long groupId : publication.getGroupIds()) {
                learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(groupId)
                        .forEach(learner -> learnerIds.add(learner.getId()));
            }
        }
        List<Learner> learners = learnerIds.isEmpty() ? List.of() : learnerRepository.findAllById(learnerIds);

        List<QuizResultsLearnerResponse> learnerRows = new ArrayList<>();
        List<QuizAttempt> latestAttempts = new ArrayList<>();
        for (Learner learner : learners) {
            List<QuizAttempt> own = attempts.stream()
                    .filter(a -> a.getLearner().getId().equals(learner.getId()))
                    .sorted(Comparator.comparing(QuizAttempt::getStartedAt))
                    .toList();
            List<QuizAttempt> done = own.stream().filter(a -> a.getCompletedAt() != null).toList();
            QuizAttempt last = done.isEmpty() ? null : done.get(done.size() - 1);
            if (last != null) {
                latestAttempts.add(last);
            }
            Score score = last == null ? null : scoreAttempt(quiz, last);
            String classLabel = last != null ? last.getGroup().getName() : learner.getGroup() == null ? null : learner.getGroup().getName();
            String status = own.stream().anyMatch(a -> a.getCompletedAt() == null) ? "IN_PROGRESS" : last != null ? "COMPLETED" : "NOT_STARTED";
            QuizResultsLearnerResponse.Latest latest = last == null || score == null ? null
                    : new QuizResultsLearnerResponse.Latest(last.getCompletedAt().toString(), score.correct(), score.total(), score.percent(),
                    score.totalMs(), score.averageMs());
            learnerRows.add(new QuizResultsLearnerResponse(learner.getId(), fullName(learner.getProfile()),
                    learner.getProfile().getFirstName(), learner.getProfile().getLastName(), learner.getPhoto(),
                    classLabel == null ? "\u2014" : classLabel, status, done.size(), latest, false));
        }

        List<QuizResultsLearnerResponse> finished = learnerRows.stream().filter(l -> l.latest() != null).toList();
        Double classAverageMs = mean(finished.stream().map(l -> (double) l.latest().averageMs()).toList());
        List<QuizResultsLearnerResponse> finalRows = learnerRows;
        if (classAverageMs != null && finished.size() >= SLOW_MIN_LEARNERS) {
            double threshold = classAverageMs * SLOW_FACTOR;
            finalRows = learnerRows.stream()
                    .map(l -> l.latest() == null ? l : new QuizResultsLearnerResponse(l.learnerId(), l.name(), l.firstName(), l.lastName(),
                            l.photo(), l.classLabel(), l.status(), l.attempts(), l.latest(), l.latest().averageMs() >= threshold))
                    .toList();
        }
        finalRows = finalRows.stream()
                .sorted(Comparator.comparing(QuizResultsLearnerResponse::classLabel).thenComparing(QuizResultsLearnerResponse::name))
                .toList();

        List<QuizAttempt> current = latestAttempts.stream().filter(a -> a.getRevision() == quiz.getRevision()).toList();
        List<QuizResultsQuestionResponse> questionRows = new ArrayList<>();
        for (int i = 0; i < quiz.getQuestions().size(); i++) {
            QuizQuestionData question = quiz.getQuestions().get(i);
            int index = i;
            long answered = current.stream().filter(a -> answerAt(a, index) != null).count();
            long correct = current.stream().filter(a -> question.correctIndex().equals(answerAt(a, index))).count();
            Double averageMs = mean(current.stream().map(a -> (double) durationAt(a, index)).toList());
            questionRows.add(new QuizResultsQuestionResponse(i + 1, question.text(), question.difficulty(), (int) answered, (int) correct,
                    current.isEmpty() ? null : (int) Math.round((correct * 100.0) / current.size()),
                    averageMs == null ? null : Math.round(averageMs)));
        }

        Double averagePercent = mean(finished.stream().map(l -> (double) l.latest().percent()).toList());
        return new QuizResultsResponse(quiz.getId(), quiz.getGrade().getName(), quiz.getSubject().getName(), quiz.getTopic(),
                quiz.getQuestions().size(), publicationInfo(publication), finalRows.size(), finished.size(),
                averagePercent == null ? null : (int) Math.round(averagePercent),
                classAverageMs == null ? null : Math.round(classAverageMs), finalRows, questionRows,
                latestAttempts.size() - current.size());
    }

    // ------------------------------------------------------------------ helpers

    private List<TimetableEntry> teachingPairs(Long profileId, AuthenticatedUser caller) {
        return teacherService.getOwnTimetable(profileId, caller);
    }

    private Grade requireTeachesGradeSubject(Long profileId, AuthenticatedUser caller, Long gradeId, Long subjectId) {
        return teachingPairs(profileId, caller).stream()
                .filter(entry -> entry.getGroup().getGrade().getId().equals(gradeId) && entry.getSubject().getId().equals(subjectId))
                .map(entry -> entry.getGroup().getGrade())
                .findFirst()
                .orElseThrow(() -> new ApiException("You can only set up quizzes for a grade and subject you teach", HttpStatus.FORBIDDEN));
    }

    private Subject subjectOf(Long profileId, AuthenticatedUser caller, Long subjectId) {
        return teachingPairs(profileId, caller).stream()
                .map(TimetableEntry::getSubject)
                .filter(subject -> subject.getId().equals(subjectId))
                .findFirst()
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
    }

    private Quiz requireQuiz(Long quizId) {
        return quizRepository.findById(quizId)
                .orElseThrow(() -> new ApiException("Quiz not found", HttpStatus.NOT_FOUND));
    }

    private Profile profileOf(Long profileId) {
        return profileRepository.getReferenceById(profileId);
    }

    static String schoolIdOf(Grade grade) {
        return String.valueOf(grade.getAccount().getId());
    }

    private QuizRowResponse toRow(Quiz quiz, Long profileId) {
        List<QuizAttempt> attempts = quizAttemptRepository.findByQuizId(quiz.getId());
        long completed = attempts.stream().filter(a -> a.getCompletedAt() != null).count();
        long open = attempts.stream().filter(a -> a.getCompletedAt() == null).count();
        QuizPublication publication = quizPublicationRepository.findByQuizId(quiz.getId()).orElse(null);
        boolean edited = quiz.getRevision() > 0;
        return new QuizRowResponse(quiz.getId(), quiz.getGrade().getId(), quiz.getGrade().getName(),
                quiz.getSubject().getId(), quiz.getSubject().getName(), quiz.getTopic(), quiz.getQuestions(),
                quiz.getCreatedBy(), quiz.getCreatedAt(), quiz.getAuthor().getId().equals(profileId),
                publicationInfo(publication), completed, open, quiz.getRevision(),
                edited ? quiz.getUpdatedAt() : null, edited ? quiz.getLastModifiedBy() : null,
                quiz.isAllowMultipleAttempts());
    }

    private QuizPublicationInfoResponse publicationInfo(QuizPublication publication) {
        if (publication == null) {
            return null;
        }
        List<Group> groups = publication.getGroupIds().isEmpty() ? List.of() : groupRepository.findAllById(publication.getGroupIds());
        groups = groups.stream()
                .sorted(Comparator.comparing((Group g) -> g.getGrade().getName()).thenComparing(Group::getName))
                .toList();
        return new QuizPublicationInfoResponse(groups.stream().map(Group::getId).toList(),
                groups.stream().map(Group::getName).toList(), publication.getPublishedAt(),
                fullName(publication.getPublishedBy()));
    }

    private static String fullName(Profile profile) {
        if (profile == null) {
            return "";
        }
        String first = profile.getFirstName() == null ? "" : profile.getFirstName().trim();
        String last = profile.getLastName() == null ? "" : profile.getLastName().trim();
        return (first + " " + last).trim();
    }

    private static Double mean(List<Double> values) {
        return values.isEmpty() ? null : values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    private static Integer answerAt(QuizAttempt attempt, int index) {
        return index < attempt.getAnswers().size() ? attempt.getAnswers().get(index) : null;
    }

    private static long durationAt(QuizAttempt attempt, int index) {
        return index < attempt.getDurationsMs().size() && attempt.getDurationsMs().get(index) != null
                ? attempt.getDurationsMs().get(index) : 0L;
    }

    /** The score of one finished attempt, from its own copy of the questions (or the quiz's, for older attempts). */
    public static Score scoreAttempt(Quiz quiz, QuizAttempt attempt) {
        return scoreAttempt(attempt.getQuestions() != null ? attempt.getQuestions() : quiz.getQuestions(), attempt);
    }

    public static Score scoreAttempt(List<QuizQuestionData> questions, QuizAttempt attempt) {
        return scoreAnswers(questions, attempt.getAnswers(), attempt.getDurationsMs());
    }

    public static Score scoreAnswers(List<QuizQuestionData> questions, List<Integer> answers, List<Long> durationsMs) {
        int total = questions.size();
        int correct = 0;
        int answered = 0;
        for (int i = 0; i < total; i++) {
            Integer chosen = i < answers.size() ? answers.get(i) : null;
            if (chosen == null) {
                continue;
            }
            answered++;
            if (chosen.equals(questions.get(i).correctIndex())) {
                correct++;
            }
        }
        long totalMs = durationsMs.stream().filter(java.util.Objects::nonNull).mapToLong(Long::longValue).sum();
        int percent = total == 0 ? 0 : Math.round((correct * 100f) / total);
        long averageMs = total == 0 ? 0 : Math.round((double) totalMs / total);
        return new Score(correct, answered, total, percent, totalMs, averageMs);
    }

    public record Score(int correct, int answered, int total, int percent, long totalMs, long averageMs) {
    }

    /** Checks and tidies approved questions. Throws the message the teacher's screen has always shown. */
    static List<QuizQuestionData> cleanQuestions(List<QuizQuestionData> questions) {
        return cleanQuestions(questions, MAX_QUESTIONS);
    }

    static List<QuizQuestionData> cleanQuestions(List<QuizQuestionData> questions, int maxQuestions) {
        if (questions == null || questions.isEmpty()) {
            throw new ApiException("A quiz needs at least one question", HttpStatus.BAD_REQUEST);
        }
        if (questions.size() > maxQuestions) {
            throw new ApiException("A quiz can have up to " + maxQuestions + " questions", HttpStatus.BAD_REQUEST);
        }
        List<QuizQuestionData> cleaned = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestionData question = questions.get(i);
            String label = "Question " + (i + 1);
            String text = question.text() == null ? "" : question.text().trim();
            if (text.isEmpty()) {
                throw new ApiException(label + " has no text", HttpStatus.BAD_REQUEST);
            }
            if (text.length() > MAX_QUESTION_TEXT) {
                throw new ApiException(label + " is longer than " + MAX_QUESTION_TEXT + " characters", HttpStatus.BAD_REQUEST);
            }
            List<String> options = question.options() == null ? List.of() : question.options();
            if (options.size() != OPTIONS) {
                throw new ApiException(label + " needs " + OPTIONS + " answer options", HttpStatus.BAD_REQUEST);
            }
            List<String> trimmedOptions = options.stream().map(option -> option == null ? "" : option.trim()).toList();
            if (trimmedOptions.stream().anyMatch(option -> option.isEmpty() || option.length() > MAX_OPTION_TEXT)) {
                throw new ApiException(label + " has an empty option, or one longer than " + MAX_OPTION_TEXT + " characters", HttpStatus.BAD_REQUEST);
            }
            long distinctOptions = trimmedOptions.stream().map(String::toLowerCase).distinct().count();
            if (distinctOptions != OPTIONS) {
                throw new ApiException(label + " has two options that are the same", HttpStatus.BAD_REQUEST);
            }
            Integer correctIndex = question.correctIndex();
            if (correctIndex == null || correctIndex < 0 || correctIndex >= OPTIONS) {
                throw new ApiException(label + " needs one correct answer", HttpStatus.BAD_REQUEST);
            }
            String difficulty = question.difficulty() != null && DIFFICULTIES.contains(question.difficulty()) ? question.difficulty() : null;
            String explanation = question.explanation() == null ? "" : question.explanation().trim();
            if (explanation.length() > MAX_EXPLANATION) {
                explanation = explanation.substring(0, MAX_EXPLANATION);
            }
            cleaned.add(new QuizQuestionData(text, trimmedOptions, correctIndex, explanation, difficulty));
        }
        return cleaned;
    }
}
