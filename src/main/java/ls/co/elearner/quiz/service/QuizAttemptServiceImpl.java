package ls.co.elearner.quiz.service;

import ls.co.elearner.assessment.service.QuizAssessmentSync;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.quiz.dto.AttemptInProgressResponse;
import ls.co.elearner.quiz.dto.AttemptProgressRequest;
import ls.co.elearner.quiz.dto.AttemptResultQuestionResponse;
import ls.co.elearner.quiz.dto.AttemptResultResponse;
import ls.co.elearner.quiz.dto.AttemptStartResponse;
import ls.co.elearner.quiz.dto.DifficultyStatResponse;
import ls.co.elearner.quiz.dto.LearnerQuestionData;
import ls.co.elearner.quiz.dto.MyQuizAttemptRowResponse;
import ls.co.elearner.quiz.dto.MyQuizDetailResponse;
import ls.co.elearner.quiz.dto.MyQuizRowResponse;
import ls.co.elearner.quiz.dto.QuizQuestionData;
import ls.co.elearner.quiz.entity.Quiz;
import ls.co.elearner.quiz.entity.QuizAttempt;
import ls.co.elearner.quiz.entity.QuizPublication;
import ls.co.elearner.quiz.repository.QuizAttemptRepository;
import ls.co.elearner.quiz.repository.QuizPublicationRepository;
import ls.co.elearner.quiz.repository.QuizRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * See {@link QuizAttemptService} for the business rules this implements; every number and message below is
 * the one the learner's screen has always shown.
 */
@Service
public class QuizAttemptServiceImpl implements QuizAttemptService {

    private static final long MAX_QUESTION_MS = 60L * 60 * 1000;
    static final int OPTIONS = 4;
    static final List<String> DIFFICULTY_ORDER = List.of("simple", "moderate", "advanced");

    private final QuizRepository quizRepository;
    private final QuizPublicationRepository quizPublicationRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final LearnerRepository learnerRepository;
    private final QuizAssessmentSync quizAssessmentSync;

    public QuizAttemptServiceImpl(QuizRepository quizRepository,
                                  QuizPublicationRepository quizPublicationRepository,
                                  QuizAttemptRepository quizAttemptRepository,
                                  LearnerRepository learnerRepository,
                                  QuizAssessmentSync quizAssessmentSync) {
        this.quizRepository = quizRepository;
        this.quizPublicationRepository = quizPublicationRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.learnerRepository = learnerRepository;
        this.quizAssessmentSync = quizAssessmentSync;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyQuizRowResponse> listMyQuizzes(Long learnerProfileId) {
        Learner learner = requireLearner(learnerProfileId);
        if (learner.getGroup() == null) {
            return List.of();
        }
        List<QuizPublication> publications = quizPublicationRepository.findByGroupId(learner.getGroup().getId());
        return publications.stream()
                .sorted((a, b) -> b.getPublishedAt().compareTo(a.getPublishedAt()))
                .map(publication -> buildRow(learner, publication.getQuiz(), publication))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MyQuizDetailResponse getMyQuizDetail(Long learnerProfileId, Long quizId) {
        Learner learner = requireLearner(learnerProfileId);
        var found = requirePublishedQuiz(learner, quizId);
        Quiz quiz = found.quiz();
        List<QuizAttempt> attempts = ascendingAttempts(quiz.getId(), learner.getId());
        List<MyQuizAttemptRowResponse> history = new ArrayList<>();
        for (int i = 0; i < attempts.size(); i++) {
            QuizAttempt attempt = attempts.get(i);
            if (attempt.getCompletedAt() == null) {
                continue;
            }
            QuizServiceImpl.Score score = QuizServiceImpl.scoreAttempt(quiz, attempt);
            history.add(new MyQuizAttemptRowResponse(attempt.getId(), i + 1, attempt.getStartedAt().toString(),
                    attempt.getCompletedAt().toString(), score.correct(), score.total(), score.percent(),
                    score.totalMs(), score.averageMs()));
        }
        QuizAttempt open = attempts.stream().filter(a -> a.getCompletedAt() == null).findFirst().orElse(null);
        MyQuizRowResponse row = buildRow(learner, quiz, found.publication());
        MyQuizDetailResponse.Open openInfo = open == null ? null
                : new MyQuizDetailResponse.Open(open.getId(), open.getStartedAt().toString(),
                        (int) open.getAnswers().stream().filter(a -> a != null).count(), questionsOf(quiz, open).size());
        return new MyQuizDetailResponse(row.quizId(), quiz.getGrade().getName(), row.subjectName(), row.topic(),
                row.questionCount(), row.publishedAt(), row.publishedByName(), row.status(), row.openAttemptId(),
                row.completedCount(), row.latest(), row.bestPercent(), history, openInfo);
    }

    @Override
    @Transactional
    public AttemptStartResponse startAttempt(Long learnerProfileId, Long quizId) {
        Learner learner = lockLearner(learnerProfileId);
        var found = requirePublishedQuiz(learner, quizId);
        Quiz quiz = found.quiz();
        QuizAttempt open = quizAttemptRepository.findByQuizIdAndLearnerIdOrderByStartedAtDesc(quizId, learner.getId())
                .stream().filter(a -> a.getCompletedAt() == null).findFirst().orElse(null);
        if (open != null) {
            return new AttemptStartResponse(open.getId());
        }
        if (!quiz.isAllowMultipleAttempts()
                && quizAttemptRepository.findByQuizIdAndLearnerIdOrderByStartedAtDesc(quizId, learner.getId())
                        .stream().anyMatch(a -> a.getCompletedAt() != null)) {
            throw new ApiException("You have already completed this quiz", HttpStatus.CONFLICT);
        }
        Instant now = Instant.now();
        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setLearner(learner);
        attempt.setGroup(learner.getGroup());
        attempt.setStartedAt(now);
        attempt.setUpdatedAt(now);
        attempt.setCurrentIndex(0);
        attempt.setAnswers(new ArrayList<>(Collections.nCopies(quiz.getQuestions().size(), null)));
        attempt.setDurationsMs(new ArrayList<>(Collections.nCopies(quiz.getQuestions().size(), 0L)));
        attempt.setQuestions(new ArrayList<>(quiz.getQuestions()));
        attempt.setRevision(quiz.getRevision());
        attempt = quizAttemptRepository.save(attempt);
        return new AttemptStartResponse(attempt.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public Object getAttempt(Long learnerProfileId, Long attemptId) {
        Learner learner = requireLearner(learnerProfileId);
        QuizAttempt attempt = requireOwnAttempt(learner, attemptId);
        Quiz quiz = attempt.getQuiz();
        if (attempt.getCompletedAt() != null) {
            return buildResult(quiz, attempt);
        }
        List<LearnerQuestionData> questions = questionsOf(quiz, attempt).stream()
                .map(q -> new LearnerQuestionData(q.text(), q.options(), q.difficulty()))
                .toList();
        return new AttemptInProgressResponse("IN_PROGRESS", attempt.getId(), quiz.getId(), quiz.getGrade().getName(),
                quiz.getSubject().getName(), quiz.getTopic(), attempt.getStartedAt().toString(), questions,
                attempt.getCurrentIndex(), attempt.getAnswers(), attempt.getDurationsMs());
    }

    @Override
    @Transactional
    public void saveProgress(Long learnerProfileId, Long attemptId, AttemptProgressRequest progress) {
        Learner learner = requireLearner(learnerProfileId);
        QuizAttempt attempt = requireOwnAttempt(learner, attemptId);
        if (attempt.getCompletedAt() != null) {
            throw new ApiException("This attempt has already been submitted", HttpStatus.BAD_REQUEST);
        }
        applyProgress(questionsOf(attempt.getQuiz(), attempt).size(), attempt, progress);
    }

    @Override
    @Transactional
    public Object submitAttempt(Long learnerProfileId, Long attemptId, AttemptProgressRequest progress) {
        Learner learner = requireLearner(learnerProfileId);
        QuizAttempt attempt = requireOwnAttempt(learner, attemptId);
        if (attempt.getCompletedAt() != null) {
            throw new ApiException("This attempt has already been submitted", HttpStatus.BAD_REQUEST);
        }
        applyProgress(questionsOf(attempt.getQuiz(), attempt).size(), attempt, progress);
        attempt.setCompletedAt(attempt.getUpdatedAt());
        QuizServiceImpl.Score score = QuizServiceImpl.scoreAttempt(attempt.getQuiz(), attempt);
        quizAssessmentSync.recordMark(attempt.getQuiz(), attempt.getGroup(), learner, BigDecimal.valueOf(score.correct()));
        return buildResult(attempt.getQuiz(), attempt);
    }

    // ------------------------------------------------------------------ helpers

    private Learner requireLearner(Long learnerProfileId) {
        return learnerRepository.findByProfileId(learnerProfileId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
    }

    private Learner lockLearner(Long learnerProfileId) {
        Long learnerId = requireLearner(learnerProfileId).getId();
        return learnerRepository.findByIdForUpdate(learnerId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
    }

    private record FoundQuiz(Quiz quiz, QuizPublication publication) {
    }

    private FoundQuiz requirePublishedQuiz(Learner learner, Long quizId) {
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        QuizPublication publication = quiz == null ? null : quizPublicationRepository.findByQuizId(quizId).orElse(null);
        if (quiz == null || publication == null || learner.getGroup() == null
                || !publication.getGroupIds().contains(learner.getGroup().getId())) {
            throw new ApiException("This quiz is not available to you", HttpStatus.NOT_FOUND);
        }
        return new FoundQuiz(quiz, publication);
    }

    private QuizAttempt requireOwnAttempt(Learner learner, Long attemptId) {
        return quizAttemptRepository.findByIdAndLearnerId(attemptId, learner.getId())
                .orElseThrow(() -> new ApiException("Attempt not found", HttpStatus.NOT_FOUND));
    }

    private List<QuizAttempt> ascendingAttempts(Long quizId, Long learnerId) {
        List<QuizAttempt> attempts = new ArrayList<>(
                quizAttemptRepository.findByQuizIdAndLearnerIdOrderByStartedAtDesc(quizId, learnerId));
        Collections.reverse(attempts);
        return attempts;
    }

    private static List<QuizQuestionData> questionsOf(Quiz quiz, QuizAttempt attempt) {
        return attempt.getQuestions() != null ? attempt.getQuestions() : quiz.getQuestions();
    }

    private MyQuizRowResponse buildRow(Learner learner, Quiz quiz, QuizPublication publication) {
        QuizAttemptState state = QuizAttemptState.of(quiz, ascendingAttempts(quiz.getId(), learner.getId()));
        return new MyQuizRowResponse(quiz.getId(), quiz.getSubject().getName(), quiz.getTopic(), quiz.getQuestions().size(),
                publication.getPublishedAt().toString(), fullName(publication.getPublishedBy()), state.status(),
                state.openAttemptId(), state.completedCount(), state.latest(), state.bestPercent());
    }

    /** Checks what the screen sent and writes it into the attempt. A question's time can only grow, never shrink. */
    static void applyProgress(int n, QuizAttempt attempt, AttemptProgressRequest progress) {
        if (progress == null || progress.answers() == null || progress.durationsMs() == null) {
            throw new ApiException("Nothing to save", HttpStatus.BAD_REQUEST);
        }
        if (progress.answers().size() != n || progress.durationsMs().size() != n) {
            throw new ApiException("The answers do not match the quiz", HttpStatus.BAD_REQUEST);
        }
        for (Integer answer : progress.answers()) {
            if (answer != null && (answer < 0 || answer >= OPTIONS)) {
                throw new ApiException("An answer is not one of the options", HttpStatus.BAD_REQUEST);
            }
        }
        attempt.setAnswers(new ArrayList<>(progress.answers()));
        List<Long> durations = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Long sentMs = progress.durationsMs().get(i);
            long sent = sentMs != null && sentMs > 0 ? Math.min(sentMs, MAX_QUESTION_MS) : 0;
            long existing = i < attempt.getDurationsMs().size() && attempt.getDurationsMs().get(i) != null
                    ? attempt.getDurationsMs().get(i) : 0;
            durations.add(Math.max(existing, sent));
        }
        attempt.setDurationsMs(durations);
        attempt.setCurrentIndex(Math.min(Math.max(progress.currentIndex(), 0), Math.max(n - 1, 0)));
        attempt.setUpdatedAt(Instant.now());
    }

    private AttemptResultResponse buildResult(Quiz quiz, QuizAttempt attempt) {
        QuizServiceImpl.Score score = QuizServiceImpl.scoreAttempt(quiz, attempt);
        List<QuizAttempt> ordered = ascendingAttempts(quiz.getId(), attempt.getLearner().getId());
        int attemptNumber = 1;
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).getId().equals(attempt.getId())) {
                attemptNumber = i + 1;
                break;
            }
        }
        List<QuizQuestionData> questions = questionsOf(quiz, attempt);
        List<AttemptResultQuestionResponse> questionRows = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestionData question = questions.get(i);
            Integer chosen = i < attempt.getAnswers().size() ? attempt.getAnswers().get(i) : null;
            long durationMs = i < attempt.getDurationsMs().size() && attempt.getDurationsMs().get(i) != null
                    ? attempt.getDurationsMs().get(i) : 0;
            questionRows.add(new AttemptResultQuestionResponse(i + 1, question.text(), question.options(),
                    question.difficulty(), chosen, question.correctIndex(), question.correctIndex().equals(chosen),
                    durationMs, question.explanation()));
        }
        AttemptResultResponse.Slowest slowest = null;
        for (AttemptResultQuestionResponse q : questionRows) {
            if (slowest == null || q.durationMs() > slowest.durationMs()) {
                slowest = new AttemptResultResponse.Slowest(q.number(), q.durationMs());
            }
        }
        List<DifficultyStatResponse> byDifficulty = DIFFICULTY_ORDER.stream()
                .map(difficulty -> {
                    List<AttemptResultQuestionResponse> group = questionRows.stream()
                            .filter(q -> difficulty.equals(q.difficulty())).toList();
                    if (group.isEmpty()) {
                        return null;
                    }
                    long correct = group.stream().filter(AttemptResultQuestionResponse::isCorrect).count();
                    long averageMs = Math.round(group.stream().mapToLong(AttemptResultQuestionResponse::durationMs).average().orElse(0));
                    return new DifficultyStatResponse(difficulty, (int) correct, group.size(), averageMs);
                })
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());

        Instant completedAt = attempt.getCompletedAt() != null ? attempt.getCompletedAt() : attempt.getUpdatedAt();
        return new AttemptResultResponse("COMPLETED", attempt.getId(), quiz.getId(), quiz.getGrade().getName(),
                quiz.getSubject().getName(), quiz.getTopic(), attemptNumber, attempt.getStartedAt().toString(),
                completedAt.toString(), score.correct(), score.answered(), score.total(), score.percent(),
                score.totalMs(), score.averageMs(), slowest, byDifficulty, questionRows, false);
    }

    private static String fullName(Profile profile) {
        if (profile == null) {
            return "";
        }
        String first = profile.getFirstName() == null ? "" : profile.getFirstName().trim();
        String last = profile.getLastName() == null ? "" : profile.getLastName().trim();
        return (first + " " + last).trim();
    }
}
