package ls.co.elearner.learner.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.repository.AccountRepository;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.activity.service.ActivityActor;
import ls.co.elearner.activity.service.ActivityService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import org.springframework.security.crypto.password.PasswordEncoder;
import ls.co.elearner.grade.service.GradeService;
import ls.co.elearner.learner.dto.AllocateLearnersRequest;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import ls.co.elearner.learner.repository.LearnerGroupAllocationRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.learner.repository.LearnerSlowFlagRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearnerServiceImplTest {

    @Mock
    private LearnerRepository learnerRepository;

    @Mock
    private LearnerGroupAllocationRepository learnerGroupAllocationRepository;

    @Mock
    private ProfileService profileService;

    @Mock
    private AccountService accountService;

    @Mock
    private GradeService gradeService;

    @Mock
    private ActivityService activityService;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private LearnerSlowFlagRepository learnerSlowFlagRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ActivityActor activityActor;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
        private LearnerServiceImpl learnerService;

    @Test
    void addLearnerRejectsDuplicateEmailAddress() {
        Account account = new Account();
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        doThrow(new ApiException("\"learner@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(profileService).checkIfEmailAddressAlreadyExists("learner@school.test");

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "learner@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, false, "2026MKN99");

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.addLearner(request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void updateLearnerThrowsWhenLearnerNotFound() {
        when(learnerRepository.findById(99L)).thenReturn(Optional.empty());

        UpdateLearnerRequest request = new UpdateLearnerRequest("Jane", null, null, null, null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(99L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void updateLearnerRejectsEmailAddressInUseByAnotherProfile() {
        Profile profile = new Profile();
        profile.setEmailAddress("old@school.test");
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        doThrow(new ApiException("\"taken@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(profileService).checkIfEmailAddressAlreadyExists("taken@school.test");

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, "Taken@School.test", null, null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(7L, request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void updateLearnerAcceptsUnchangedEmailAddressWithoutUniquenessCheck() {
        Profile profile = new Profile();
        profile.setEmailAddress("same@school.test");
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(8L)).thenReturn(Optional.of(learner));

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, "Same@School.test", null, null, null, null, null, null, null, null);

        learnerService.updateLearner(8L, request);

        assertEquals("same@school.test", profile.getEmailAddress());
        verify(profileService, never()).checkIfEmailAddressAlreadyExists(any());
        verify(learnerRepository).save(learner);
    }

    @Test
    void generatesStudentNumberFromSchoolNameCode() {
        AuthContext.set(new AuthenticatedUser(1L, 1L, "admin@school.test", Role.ADMIN));
        Account account = new Account();
        account.setId(1L);
        account.setName("Phethahatso English Medium");
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, true, null);
        stubSaveReturnsArgument();
        learnerService.addLearner(request);

        ArgumentCaptor<Learner> captor = ArgumentCaptor.forClass(Learner.class);
        verify(learnerRepository).save(captor.capture());
        String year = String.valueOf(LocalDate.now().getYear());
        assertEquals(year + "PHT" + "01", captor.getValue().getStudentNumber());
        assertEquals("PHT", account.getSchoolCode());
        assertEquals(1, account.getStudentNumberCounter());
    }

    @Test
    void generatedStudentNumberReusesExistingSchoolCodeAndIncrements() {
        AuthContext.set(new AuthenticatedUser(1L, 1L, "admin@school.test", Role.ADMIN));
        Account account = new Account();
        account.setId(1L);
        account.setSchoolCode("PHT");
        account.setStudentNumberCounter(41);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, true, null);
        stubSaveReturnsArgument();

        learnerService.addLearner(request);

        ArgumentCaptor<Learner> captor = ArgumentCaptor.forClass(Learner.class);
        verify(learnerRepository).save(captor.capture());
        String year = String.valueOf(LocalDate.now().getYear());
        assertEquals(year + "PHT" + "42", captor.getValue().getStudentNumber());
        verify(accountRepository, never()).existsBySchoolCode(any());
    }

    @Test
    void schoolCodeConflictAddsNumericSuffix() {
        AuthContext.set(new AuthenticatedUser(1L, 1L, "admin@school.test", Role.ADMIN));
        Account account = new Account();
        account.setId(1L);
        account.setName("Phetholo");
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(accountRepository.existsBySchoolCode("PHT")).thenReturn(true);
        when(accountRepository.existsBySchoolCode("PHT1")).thenReturn(false);

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, true, null);
        stubSaveReturnsArgument();

        learnerService.addLearner(request);

        assertEquals("PHT1", account.getSchoolCode());
        ArgumentCaptor<Learner> captor = ArgumentCaptor.forClass(Learner.class);
        verify(learnerRepository).save(captor.capture());
        String year = String.valueOf(LocalDate.now().getYear());
        assertEquals(year + "PHT1" + "01", captor.getValue().getStudentNumber());
    }

    @Test
    void schoolNameCodeSkipsVowelsAndNonLetters() {
        assertEquals("PHT", LearnerServiceImpl.schoolNameCode("Phethahatso English Medium"));
        assertEquals("STN", LearnerServiceImpl.schoolNameCode("St. Nicholas 1"));
        assertEquals("AI1", LearnerServiceImpl.schoolNameCode("Ai"));
        assertEquals("A12", LearnerServiceImpl.schoolNameCode("A"));
    }

    @Test
    void adminManualStudentNumberIsStoredWhenUnique() {
        AuthContext.set(new AuthenticatedUser(1L, 1L, "admin@school.test", Role.ADMIN));
        Account account = new Account();
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(learnerRepository.existsByStudentNumber("MANUAL-123")).thenReturn(false);

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, false, "MANUAL-123");
        stubSaveReturnsArgument();

        learnerService.addLearner(request);

        ArgumentCaptor<Learner> captor = ArgumentCaptor.forClass(Learner.class);
        verify(learnerRepository).save(captor.capture());
        assertEquals("MANUAL-123", captor.getValue().getStudentNumber());
        verify(accountRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void adminManualStudentNumberRejectedWhenAlreadyInUse() {
        AuthContext.set(new AuthenticatedUser(1L, 1L, "admin@school.test", Role.ADMIN));
        Account account = new Account();
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(learnerRepository.existsByStudentNumber("DUP-1")).thenReturn(true);

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, false, "DUP-1");

        assertThrows(IllegalArgumentException.class, () -> learnerService.addLearner(request));
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void nonAdminCallerGetsGeneratedStudentNumber() {
        AuthContext.set(new AuthenticatedUser(2L, 1L, "teacher@school.test", Role.TEACHER));
        Account account = new Account();
        account.setId(1L);
        account.setName("Phethahatso English Medium");
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(accountRepository.existsBySchoolCode("PHT")).thenReturn(false);

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, true, null);
        stubSaveReturnsArgument();

        learnerService.addLearner(request);

        ArgumentCaptor<Learner> captor = ArgumentCaptor.forClass(Learner.class);
        verify(learnerRepository).save(captor.capture());
        assertNotNull(captor.getValue().getStudentNumber());
        assertEquals("2026PHT01", captor.getValue().getStudentNumber());
    }

    @Test
    void generationRejectsWhenSequenceExhausted() {
        AuthContext.set(new AuthenticatedUser(1L, 1L, "admin@school.test", Role.ADMIN));
        Account account = new Account();
        account.setId(1L);
        account.setSchoolCode("00003");
        account.setStudentNumberCounter(9999);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "Jane", "Doe", "jane@school.test", IdentificationType.ID, "9001015800088", "0821234567",
                null, null, null, true, null);

        assertThrows(IllegalArgumentException.class, () -> learnerService.addLearner(request));
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @AfterEach
    void clearAuthContext() {
        AuthContext.clear();
    }

    @Test
    void teacherUpdatesPersonalDetailsInClassTheyTeach() {
        AuthContext.set(new AuthenticatedUser(3L, 30L, "teacher@school.test", Role.TEACHER));
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setEmailAddress("old@school.test");
        Group group = new Group();
        group.setId(10L);
        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(group);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(timetableEntryRepository.existsByTeacherProfileIdAndGroupId(3L, 10L)).thenReturn(true);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                "Jane", "Doe", "New@School.test", "0821234567", null, null, null, null, null, null, null);

        learnerService.updateLearner(7L, request);

        assertEquals("Jane", profile.getFirstName());
        assertEquals("Doe", profile.getLastName());
        assertEquals("new@school.test", profile.getEmailAddress());
        assertEquals("0821234567", profile.getContactNumber());
        verify(profileService).checkIfEmailAddressAlreadyExists("new@school.test");
        verify(learnerRepository).save(learner);
    }

    @Test
    void teacherCannotEditLearnerInClassTheyDoNotTeach() {
        AuthContext.set(new AuthenticatedUser(3L, 30L, "teacher@school.test", Role.TEACHER));
        Profile profile = new Profile();
        profile.setFirstName("Old");
        Group group = new Group();
        group.setId(10L);
        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(group);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(timetableEntryRepository.existsByTeacherProfileIdAndGroupId(3L, 10L)).thenReturn(false);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                "New", null, null, null, null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(7L, request));

        assertEquals(HttpStatus.FORBIDDEN, exception.getHttpStatus());
        assertEquals("Old", profile.getFirstName());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void teacherCannotMoveLearnerToClassTheyDoNotTeach() {
        AuthContext.set(new AuthenticatedUser(3L, 30L, "teacher@school.test", Role.TEACHER));
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);
        Learner learner = new Learner();
        learner.setProfile(profile);
        Group currentGroup = new Group();
        currentGroup.setId(10L);
        learner.setGroup(currentGroup);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(timetableEntryRepository.existsByTeacherProfileIdAndGroupId(3L, 10L)).thenReturn(true);
        when(timetableEntryRepository.existsByTeacherProfileIdAndGroupId(3L, 20L)).thenReturn(false);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, null, null, null, null, 20L, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(7L, request));

        assertEquals(HttpStatus.FORBIDDEN, exception.getHttpStatus());
        assertEquals(10L, learner.getGroup().getId());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void teacherCannotEditLearnerWithoutGroup() {
        AuthContext.set(new AuthenticatedUser(3L, 30L, "teacher@school.test", Role.TEACHER));
        Profile profile = new Profile();
        profile.setFirstName("Old");
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                "New", null, null, null, null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(7L, request));

        assertEquals(HttpStatus.FORBIDDEN, exception.getHttpStatus());
        assertEquals("Old", profile.getFirstName());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void teacherCannotFlagLearnerWithoutSubject() {
        AuthContext.set(new AuthenticatedUser(3L, 30L, "teacher@school.test", Role.TEACHER));
        Learner learner = new Learner();
        learner.setProfile(new Profile());
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, null, null, null, null, null, true, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(7L, request));

        assertEquals(HttpStatus.FORBIDDEN, exception.getHttpStatus());
        verify(learnerSlowFlagRepository, never()).save(any());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void deleteLearnerRemovesLearner() {
        Profile profile = new Profile();
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(5L)).thenReturn(Optional.of(learner));

        learnerService.deleteLearner(5L);

        verify(learnerRepository).delete(learner);
    }

    @Test
    void updateLearnerReassignsGroupAndRecordsAllocationHistory() {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);

        Grade grade = new Grade();
        grade.setId(2L);
        Group previousGroup = new Group();
        previousGroup.setId(10L);
        previousGroup.setGrade(grade);
        Group newGroup = new Group();
        newGroup.setId(20L);
        newGroup.setGrade(grade);

        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(previousGroup);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(gradeService.getGroupForAccount(20L, 1L)).thenReturn(newGroup);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, null, null, null, null, 20L, null, null, null, "admin@school.test");

        learnerService.updateLearner(7L, request);

        assertEquals(newGroup, learner.getGroup());
        ArgumentCaptor<LearnerGroupAllocation> captor = ArgumentCaptor.forClass(LearnerGroupAllocation.class);
        verify(learnerGroupAllocationRepository).save(captor.capture());
        LearnerGroupAllocation allocation = captor.getValue();
        assertEquals(previousGroup, allocation.getPreviousGroup());
        assertEquals(newGroup, allocation.getNewGroup());
        assertEquals("admin@school.test", allocation.getPerformedBy());
    }

    @Test
    void updateLearnerSkipsAllocationHistoryWhenGroupUnchanged() {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);

        Group group = new Group();
        group.setId(10L);

        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(group);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(gradeService.getGroupForAccount(10L, 1L)).thenReturn(group);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, null, null, null, null, 10L, null, null, null, null);

        learnerService.updateLearner(7L, request);

        verify(learnerGroupAllocationRepository, never()).save(any());
    }

    @Test
    void listAllocationsReturnsLearnersForAccount() {
        Learner learner = new Learner();
        when(learnerRepository.findByProfileAccountId(1L)).thenReturn(List.of(learner));

        List<Learner> result = learnerService.listAllocations(1L);

        assertEquals(List.of(learner), result);
    }

    @Test
    void allocateLearnersAssignsEachLearnerAndRecordsHistory() {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);
        Learner learner = new Learner();
        learner.setProfile(profile);
        Group group = new Group();
        group.setId(20L);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(gradeService.getGroupForAccount(20L, 1L)).thenReturn(group);

        AllocateLearnersRequest request = new AllocateLearnersRequest(
                List.of(new AllocateLearnersRequest.LearnerAllocation(7L, 20L)), "admin@school.test");

        learnerService.allocateLearners(request);

        assertEquals(group, learner.getGroup());
        verify(learnerRepository).save(learner);
        verify(learnerGroupAllocationRepository).save(any(LearnerGroupAllocation.class));
    }

    @Test
    void allocateLearnersUnassignsWhenGroupIdIsNull() {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);
        Group previousGroup = new Group();
        previousGroup.setId(10L);
        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(previousGroup);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));

        AllocateLearnersRequest request = new AllocateLearnersRequest(
                List.of(new AllocateLearnersRequest.LearnerAllocation(7L, null)), "admin@school.test");

        learnerService.allocateLearners(request);

        assertNull(learner.getGroup());
        verify(gradeService, never()).getGroupForAccount(any(), any());
        verify(learnerGroupAllocationRepository).save(any(LearnerGroupAllocation.class));
    }

    private void stubSaveReturnsArgument() {
        when(learnerRepository.save(any(Learner.class))).thenAnswer(inv -> inv.getArgument(0));
    }

}
