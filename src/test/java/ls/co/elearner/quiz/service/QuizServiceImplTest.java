package ls.co.elearner.quiz.service;

import ls.co.elearner.assessment.service.QuizAssessmentSync;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.BusinessRuleException;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.knowledgebase.service.KnowledgeBaseService;
import ls.co.elearner.knowledgebase.service.KnowledgeBaseService.KnowledgeChunk;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.quiz.dto.GenerateQuizRequest;
import ls.co.elearner.quiz.dto.GenerateQuizResponse;
import ls.co.elearner.quiz.dto.QuizQuestionData;
import ls.co.elearner.quiz.repository.QuizAttemptRepository;
import ls.co.elearner.quiz.repository.QuizPublicationRepository;
import ls.co.elearner.quiz.repository.QuizRepository;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.teacher.service.TeacherService;
import ls.co.elearner.timetable.entity.TimetableEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizServiceImplTest {

    private static final Long PROFILE_ID = 7L;
    private static final Long GRADE_ID = 3L;
    private static final Long SUBJECT_ID = 5L;

    @Mock
    private QuizRepository quizRepository;
    @Mock
    private QuizPublicationRepository quizPublicationRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private GroupRepository groupRepository;
    @Mock
    private LearnerRepository learnerRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private TeacherService teacherService;
    @Mock
    private KnowledgeBaseService knowledgeBaseService;
    @Mock
    private QuizAssessmentSync quizAssessmentSync;

    private ChatClient.Builder chatClientBuilder;
    private ChatClient chatClient;
    private QuizServiceImpl quizService;
    private AuthenticatedUser caller;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
        chatClientBuilder = mock(ChatClient.Builder.class);
        when(chatClientBuilder.build()).thenReturn(chatClient);

        quizService = new QuizServiceImpl(quizRepository, quizPublicationRepository, quizAttemptRepository,
                groupRepository, learnerRepository, profileRepository, teacherService, knowledgeBaseService, quizAssessmentSync, chatClientBuilder);

        caller = new AuthenticatedUser(PROFILE_ID, 1L, "teacher@example.com", Role.TEACHER);
        AuthContext.set(caller);
        lenient().when(teacherService.getOwnTimetable(PROFILE_ID, caller)).thenReturn(List.of(timetableEntry(GRADE_ID, SUBJECT_ID)));
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void returnsValidatedQuestionsAndSources() {
        KnowledgeChunk chunk = new KnowledgeChunk("note-1", "Fractions", "Halves", "A half is one of two equal parts.");
        when(knowledgeBaseService.retrieveForQuiz(anyString(), anyString(), anyString(), any(), any(Integer.class)))
                .thenReturn(List.of(chunk));
        when(chatClient.prompt().system(anyString()).user(anyString()).call().entity(any(org.springframework.core.ParameterizedTypeReference.class)))
                .thenReturn(List.of(validQuestion()));

        GenerateQuizResponse response = quizService.generateQuestions(PROFILE_ID, caller,
                new GenerateQuizRequest(GRADE_ID, SUBJECT_ID, null, 1, List.of()));

        assertThat(response.questions()).hasSize(1);
        assertThat(response.questions().get(0).text()).isEqualTo("What is a half?");
        assertThat(response.sources()).isNotNull();
    }

    @Test
    void rejectsInvalidAiQuestion() {
        when(knowledgeBaseService.retrieveForQuiz(anyString(), anyString(), anyString(), any(), any(Integer.class)))
                .thenReturn(List.of(new KnowledgeChunk("note-1", "Fractions", null, "text")));
        QuizQuestionData invalid = new QuizQuestionData("Bad?", List.of("a", "b"), 0, "why", "simple");
        when(chatClient.prompt().system(anyString()).user(anyString()).call().entity(any(org.springframework.core.ParameterizedTypeReference.class)))
                .thenReturn(List.of(invalid));

        assertThatThrownBy(() -> quizService.generateQuestions(PROFILE_ID, caller,
                new GenerateQuizRequest(GRADE_ID, SUBJECT_ID, null, 1, List.of())))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getHttpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void rejectsEmptyAiOutput() {
        when(knowledgeBaseService.retrieveForQuiz(anyString(), anyString(), anyString(), any(), any(Integer.class)))
                .thenReturn(List.of(new KnowledgeChunk("note-1", "Fractions", null, "text")));
        when(chatClient.prompt().system(anyString()).user(anyString()).call().entity(any(org.springframework.core.ParameterizedTypeReference.class)))
                .thenReturn(List.of());

        assertThatThrownBy(() -> quizService.generateQuestions(PROFILE_ID, caller,
                new GenerateQuizRequest(GRADE_ID, SUBJECT_ID, null, 1, List.of())))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getHttpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void rejectsWhenNothingIngested() {
        when(knowledgeBaseService.retrieveForQuiz(anyString(), anyString(), anyString(), any(), any(Integer.class)))
                .thenReturn(List.of());

        assertThatThrownBy(() -> quizService.generateQuestions(PROFILE_ID, caller,
                new GenerateQuizRequest(GRADE_ID, SUBJECT_ID, null, 1, List.of())))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void rejectsGradeAndSubjectTheTeacherDoesNotTeach() {
        assertThatThrownBy(() -> quizService.generateQuestions(PROFILE_ID, caller,
                new GenerateQuizRequest(999L, SUBJECT_ID, null, 1, List.of())))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private static QuizQuestionData validQuestion() {
        return new QuizQuestionData("What is a half?", List.of("One of two equal parts", "A third", "A whole", "Zero"),
                0, "A half is one of two equal parts.", "simple");
    }

    private static TimetableEntry timetableEntry(Long gradeId, Long subjectId) {
        Account account = new Account();
        account.setId(1L);
        Grade grade = new Grade();
        grade.setId(gradeId);
        grade.setName("Grade 6");
        grade.setAccount(account);
        Group group = new Group();
        group.setGrade(grade);
        Subject subject = new Subject();
        subject.setId(subjectId);
        subject.setName("Maths");
        TimetableEntry entry = new TimetableEntry();
        entry.setGroup(group);
        entry.setSubject(subject);
        return entry;
    }
}
