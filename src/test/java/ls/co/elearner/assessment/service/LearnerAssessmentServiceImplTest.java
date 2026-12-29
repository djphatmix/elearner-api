package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse;
import ls.co.elearner.assessment.dto.LearnerAssessmentsResponse.AssessmentItemDto;
import ls.co.elearner.assessment.entity.Assessment;
import ls.co.elearner.assessment.entity.AssessmentKind;
import ls.co.elearner.assessment.entity.AssessmentMark;
import ls.co.elearner.assessment.repository.AssessmentMarkRepository;
import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.quiz.repository.QuizAttemptRepository;
import ls.co.elearner.quiz.repository.PractiseQuizRepository;
import ls.co.elearner.quiz.repository.QuizPublicationRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearnerAssessmentServiceImplTest {

    @Mock
    private LearnerRepository learnerRepository;
    @Mock
    private AssessmentRepository assessmentRepository;
    @Mock
    private AssessmentMarkRepository assessmentMarkRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private QuizPublicationRepository quizPublicationRepository;
    @Mock
    private PractiseQuizRepository practiseQuizRepository;
    @Mock
    private TimetableEntryRepository timetableEntryRepository;
    private final Clock clock = Clock.fixed(Instant.parse("2025-01-15T00:00:00Z"), ZoneOffset.UTC);
    private LearnerAssessmentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LearnerAssessmentServiceImpl(learnerRepository, assessmentRepository,
                assessmentMarkRepository, quizAttemptRepository, quizPublicationRepository,
                practiseQuizRepository, timetableEntryRepository, clock);
    }

    @Test
    void returnsOwnAveragesAndPosition() {
        Group group = new Group();
        group.setId(10L);
        Subject maths = new Subject();
        maths.setId(100L);
        maths.setName("Maths");

        Assessment a1 = assessment(1L, group, maths, new BigDecimal("100"));
        Assessment a2 = assessment(2L, group, maths, new BigDecimal("50"));

        Learner me = learner(1L, 11L, group);
        Learner peerA = learner(2L, 12L, group);
        Learner peerB = learner(3L, 13L, group);

        Profile myProfile = me.getProfile();
        AuthenticatedUser caller = new AuthenticatedUser(myProfile.getId(), 1L, "me@example.com", Role.LEARNER);

        when(learnerRepository.findById(1L)).thenReturn(Optional.of(me));
        when(assessmentRepository.findByGroupIdOrderByDueDateAscIdAsc(10L)).thenReturn(List.of(a1, a2));
        when(assessmentMarkRepository.findByAssessmentIdInAndLearnerId(anyList(), anyLong()))
                .thenReturn(List.of(mark(a1, me, "80")));
        when(assessmentMarkRepository.findByAssessmentIdIn(anyList())).thenReturn(List.of(
                mark(a1, me, "80"),
                mark(a1, peerA, "90"), mark(a2, peerA, "25"),
                mark(a1, peerB, "60")));

        LearnerAssessmentsResponse response = service.getLearnerAssessments(caller, 1L);

        assertThat(response.subjects()).hasSize(1);
        LearnerAssessmentsResponse.SubjectSummaryDto summary = response.subjects().get(0);
        assertThat(summary.learnerAverage()).isEqualByComparingTo("80.0");
        assertThat(summary.classAverage()).isEqualByComparingTo("70.0");
        assertThat(summary.position()).isEqualTo(1);
        assertThat(summary.classSize()).isEqualTo(3);

        assertThat(response.marks()).hasSize(1);
        assertThat(response.marks().get(0).percent()).isEqualByComparingTo("80.0000");
    }

    @Test
    void listsScoredAndUnscoredAssessmentsIncludingQuizzes() {
        Group group = new Group();
        group.setId(10L);
        Subject maths = new Subject();
        maths.setId(100L);
        maths.setName("Maths");

        Assessment quiz = assessment(1L, group, maths, new BigDecimal("5"));
        quiz.setKind(AssessmentKind.QUIZ);
        ls.co.elearner.quiz.entity.Quiz quizEntity = new ls.co.elearner.quiz.entity.Quiz();
        quizEntity.setId(77L);
        quiz.setQuiz(quizEntity);
        Assessment pending = assessment(2L, group, maths, new BigDecimal("50"));

        Learner me = learner(1L, 11L, group);
        AuthenticatedUser caller = new AuthenticatedUser(11L, 1L, "me@example.com", Role.LEARNER);

        when(learnerRepository.findById(1L)).thenReturn(Optional.of(me));
        when(assessmentRepository.findByGroupIdOrderByDueDateAscIdAsc(10L)).thenReturn(List.of(quiz, pending));
        when(assessmentMarkRepository.findByAssessmentIdInAndLearnerId(anyList(), anyLong()))
                .thenReturn(List.of(mark(quiz, me, "4")));
        when(assessmentMarkRepository.findByAssessmentIdIn(anyList())).thenReturn(List.of(mark(quiz, me, "4")));

        LearnerAssessmentsResponse response = service.getLearnerAssessments(caller, 1L);

        assertThat(response.assessments()).hasSize(2);
        AssessmentItemDto first = response.assessments().get(0);
        assertThat(first.quizId()).isEqualTo(77L);
        assertThat(first.kind()).isEqualTo(AssessmentKind.QUIZ);
        assertThat(first.status()).isEqualTo("MARKED");
        assertThat(first.score()).isEqualByComparingTo("4");
        AssessmentItemDto second = response.assessments().get(1);
        assertThat(second.quizId()).isNull();
        assertThat(second.status()).isEqualTo("NOT_COMPLETED");
        assertThat(second.score()).isNull();
        assertThat(response.marks()).hasSize(1);
    }

    @Test
    void returnsEmptyWhenLearnerHasNoGroup() {
        Learner me = learner(1L, 11L, null);
        AuthenticatedUser caller = new AuthenticatedUser(11L, 1L, "me@example.com", Role.LEARNER);
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(me));

        LearnerAssessmentsResponse response = service.getLearnerAssessments(caller, 1L);

        assertThat(response.subjects()).isEmpty();
        assertThat(response.marks()).isEmpty();
    }

    @Test
    void forbidsViewingAnotherLearner() {
        Learner other = learner(2L, 12L, null);
        AuthenticatedUser caller = new AuthenticatedUser(11L, 1L, "me@example.com", Role.LEARNER);
        when(learnerRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.getLearnerAssessments(caller, 2L))
                .isInstanceOf(ApiException.class)
                .hasMessage("You can only view your own assessments");
    }

    @Test
    void returnsNotFoundForUnknownLearner() {
        AuthenticatedUser caller = new AuthenticatedUser(11L, 1L, "me@example.com", Role.LEARNER);
        when(learnerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getLearnerAssessments(caller, 99L))
                .isInstanceOf(ApiException.class)
                .hasMessage("Learner not found");
    }

    private static Assessment assessment(Long id, Group group, Subject subject, BigDecimal maxScore) {
        Assessment assessment = new Assessment();
        assessment.setId(id);
        assessment.setGroup(group);
        assessment.setSubject(subject);
        assessment.setKind(AssessmentKind.TEST);
        assessment.setTitle("Test " + id);
        assessment.setMaxScore(maxScore);
        assessment.setDueDate(LocalDate.of(2025, 1, id.intValue()));
        assessment.setAssignedDate(LocalDate.of(2025, 1, 1));
        return assessment;
    }

    private static Learner learner(Long id, Long profileId, Group group) {
        Profile profile = new Profile();
        profile.setId(profileId);
        Account account = new Account();
        account.setId(1L);
        profile.setAccount(account);
        Learner learner = new Learner();
        learner.setId(id);
        learner.setProfile(profile);
        learner.setGroup(group);
        return learner;
    }

    private static AssessmentMark mark(Assessment assessment, Learner learner, String score) {
        AssessmentMark mark = new AssessmentMark();
        mark.setAssessment(assessment);
        mark.setLearner(learner);
        mark.setScore(new BigDecimal(score));
        return mark;
    }
}
