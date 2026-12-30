package ls.co.elearner.subject.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.subject.dto.CreateSubjectRequest;
import ls.co.elearner.subject.dto.SubjectResponse;
import ls.co.elearner.subject.dto.SubjectWeightingRequest;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubjectServiceImplTest {

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private GradeRepository gradeRepository;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private SubjectServiceImpl subjectService;

    @BeforeEach
    void setUpAuthContext() {
        AuthContext.set(new AuthenticatedUser(1L, 4L, "admin@test", Role.ADMIN));
    }

    @AfterEach
    void clearAuthContext() {
        AuthContext.clear();
    }

    @Test
    void createSubjectWithoutGradesDefaultsToAllAccountGrades() {
        Account account = new Account();
        account.setId(4L);
        Grade gradeOne = new Grade();
        gradeOne.setId(10L);
        gradeOne.setAccount(account);
        Grade gradeTwo = new Grade();
        gradeTwo.setId(11L);
        gradeTwo.setAccount(account);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(gradeRepository.findByAccountIdOrderByNameAsc(4L)).thenReturn(List.of(gradeOne, gradeTwo));
        when(gradeRepository.findAllById(Set.of(10L, 11L))).thenReturn(List.of(gradeOne, gradeTwo));
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, List.of(), null));

        assertEquals(List.of(10L, 11L), response.gradeIds());
    }

    @Test
    void createSubjectWithCodeAndNameOnlyLeavesOptionalFieldsEmpty() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(gradeRepository.findByAccountIdOrderByNameAsc(4L)).thenReturn(List.of());
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, null, null));

        assertEquals("MATH", response.code());
        assertEquals("Mathematics", response.name());
        assertNull(response.description());
        assertEquals(List.of(), response.topics());
        assertEquals(List.of(), response.gradeIds());
        assertNull(response.weighting());
    }

    @Test
    void createSubjectRejectsDuplicateCode() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, null, null)));

        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
    }

    @Test
    void createSubjectSkipsDuplicateTopicsIgnoringCase() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(inv -> inv.getArgument(0));

        subjectService.createSubject(new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null,
                List.of("Algebra", "algebra"), null));

        ArgumentCaptor<Subject> captor = ArgumentCaptor.forClass(Subject.class);
        verify(subjectRepository).save(captor.capture());
        assertEquals(1, captor.getValue().getTopics().size());
        assertEquals("Algebra", captor.getValue().getTopics().get(0).getName());
    }

    @Test
    void createSubjectStoresWeighting() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = subjectService.createSubject(new CreateSubjectRequest(4L, "MATH", "Mathematics",
                null, null, List.of("Algebra"),
                new SubjectWeightingRequest(new BigDecimal("40.0"), new BigDecimal("20.0"),
                        new BigDecimal("30.0"), new BigDecimal("10.0"))));

        assertEquals(new BigDecimal("40.0"), response.weighting().assignment());
        assertEquals(List.of("Algebra"), response.topics());
    }

    @Test
    void createSubjectRejectsWeightingNotTotalling100() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, List.of(),
                        new SubjectWeightingRequest(new BigDecimal("40"), new BigDecimal("20"),
                                new BigDecimal("30"), new BigDecimal("20")))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
    }

    @Test
    void createSubjectAcceptsPartialWeighting() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, List.of(),
                        new SubjectWeightingRequest(new BigDecimal("50"), null, null, null)));

        verify(subjectRepository).save(any(Subject.class));
    }

    @Test
    void createSubjectAcceptsWeightingTotalling100WithDecimals() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, List.of(),
                        new SubjectWeightingRequest(new BigDecimal("40.0"), new BigDecimal("20.0"),
                                new BigDecimal("30.0"), new BigDecimal("10.0"))));

        assertEquals(new BigDecimal("10.0"), response.weighting().quiz());
    }

    @Test
    void createSubjectWithoutWeightingUsesNullWeighting() {
        Account account = new Account();
        account.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(account);
        when(subjectRepository.existsByAccountIdAndCode(4L, "MATH")).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = subjectService.createSubject(
                new CreateSubjectRequest(4L, "MATH", "Mathematics", null, null, List.of(), null));

        assertNull(response.weighting());
    }

    @Test
    void updateWeightingReplacesWeighting() {
        Subject subject = new Subject();
        subject.setId(7L);
        Account account = new Account();
        account.setId(4L);
        subject.setAccount(account);
        when(subjectRepository.findByIdAndAccountId(7L, 4L)).thenReturn(java.util.Optional.of(subject));
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = subjectService.updateWeighting(4L, 7L,
                new SubjectWeightingRequest(new BigDecimal("60"), new BigDecimal("20"),
                        new BigDecimal("10"), new BigDecimal("10")));

        assertEquals(new BigDecimal("60"), response.weighting().assignment());
        assertEquals(new BigDecimal("10"), response.weighting().quiz());
    }

    @Test
    void updateWeightingRejectsTotalNotEqualTo100() {
        Subject subject = new Subject();
        subject.setId(7L);
        when(subjectRepository.findByIdAndAccountId(7L, 4L)).thenReturn(java.util.Optional.of(subject));

        ApiException ex = assertThrows(ApiException.class, () -> subjectService.updateWeighting(4L, 7L,
                new SubjectWeightingRequest(new BigDecimal("60"), new BigDecimal("20"),
                        new BigDecimal("10"), new BigDecimal("20"))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
    }
}
