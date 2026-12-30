package ls.co.elearner.teacher.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.assessment.service.AssessmentService;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.http.HttpStatus;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.TeacherQualificationDto;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.model.TeacherClass;
import ls.co.elearner.teacher.entity.TeacherQualification;
import ls.co.elearner.teacher.repository.TeacherRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherServiceImplTest {

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private ProfileService profileService;

    @Mock
    private AccountService accountService;

    @Mock
    private GradeRepository gradeRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private TimetableEntryRepository timetableEntryRepository;

    @Mock
    private AssessmentService assessmentService;

    @InjectMocks
    private TeacherServiceImpl teacherService;

    private static Teacher teacherWithProfile(long profileId) {
        Profile profile = new Profile();
        profile.setId(profileId);
        Teacher teacher = new Teacher();
        teacher.setProfile(profile);
        return teacher;
    }

    @Test
    void ownClassAssignmentsAllowsTheTeacherThemself() {
        Teacher teacher = teacherWithProfile(18L);
        when(teacherRepository.findByProfileId(18L)).thenReturn(Optional.of(teacher));
        AuthenticatedUser caller = new AuthenticatedUser(18L, 4L, "t@x.test", Role.TEACHER);

        assertTrue(teacherService.getOwnClassAssignments(18L, caller).isEmpty());
    }

    @Test
    void ownClassAssignmentsRejectsAnotherTeacher() {
        when(teacherRepository.findByProfileId(18L)).thenReturn(Optional.of(teacherWithProfile(18L)));
        AuthenticatedUser caller = new AuthenticatedUser(99L, 5L, "other@x.test", Role.TEACHER);

        ApiException exception = assertThrows(ApiException.class,
                () -> teacherService.getOwnClassAssignments(18L, caller));

        assertEquals(HttpStatus.FORBIDDEN, exception.getHttpStatus());
    }

    @Test
    void ownClassAssignmentsDeduplicateByClassAndSubjectFromTimetable() {
        Teacher teacher = teacherWithProfile(18L);
        when(teacherRepository.findByProfileId(18L)).thenReturn(Optional.of(teacher));

        Group group = new Group();
        group.setId(10L);
        Subject subject = new Subject();
        subject.setId(5L);

        TimetableEntry mondayLesson = new TimetableEntry();
        mondayLesson.setGroup(group);
        mondayLesson.setSubject(subject);
        TimetableEntry tuesdayLesson = new TimetableEntry();
        tuesdayLesson.setGroup(group);
        tuesdayLesson.setSubject(subject);

        when(timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(18L))
                .thenReturn(List.of(mondayLesson, tuesdayLesson));
        AuthenticatedUser caller = new AuthenticatedUser(18L, 4L, "t@x.test", Role.TEACHER);

        List<TeacherClass> classes = teacherService.getOwnClassAssignments(18L, caller);

        assertEquals(1, classes.size());
        assertSame(group, classes.get(0).group());
        assertSame(subject, classes.get(0).subject());
        assertSame(teacher, classes.get(0).teacher());
    }

    @Test
    void ownTimetableAllowsAdmin() {
        when(teacherRepository.findByProfileId(18L)).thenReturn(Optional.of(teacherWithProfile(18L)));
        when(timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(18L))
                .thenReturn(List.of());
        AuthenticatedUser caller = new AuthenticatedUser(1L, 1L, "admin@x.test", Role.ADMIN);

        assertTrue(teacherService.getOwnTimetable(18L, caller).isEmpty());
    }

    @Test
    void ownTimetableThrowsNotFoundForUnknownTeacher() {
        when(teacherRepository.findByProfileId(404L)).thenReturn(Optional.empty());
        AuthenticatedUser caller = new AuthenticatedUser(1L, 1L, "admin@x.test", Role.SUPER_ADMIN);

        ApiException exception = assertThrows(ApiException.class,
                () -> teacherService.getOwnTimetable(404L, caller));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void addTeacherRejectsDuplicateEmailAddress() {
        when(accountService.getAccount(1L)).thenReturn(new Account());
        doThrow(new ApiException("\"teacher@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(profileService).checkIfEmailAddressAlreadyExists("teacher@school.test");

        CreateTeacherRequest request = new CreateTeacherRequest(
                1L, "Jane", "Doe", "teacher@school.test", "0821234567",
                IdentificationType.ID, "9001015800088", null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> teacherService.addTeacher(request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(teacherRepository, never()).save(any(Teacher.class));
    }

    @Test
    void updateTeacherThrowsWhenTeacherNotFound() {
        when(teacherRepository.findById(anyLong())).thenReturn(Optional.empty());

        UpdateTeacherRequest request = new UpdateTeacherRequest(null, "Jane", null, null, null, null, null,
                null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> teacherService.updateTeacher(99L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void deleteTeacherRemovesTeacherAndProfile() {
        Profile profile = new Profile();
        Teacher teacher = new Teacher();
        teacher.setProfile(profile);
        when(teacherRepository.findById(5L)).thenReturn(Optional.of(teacher));

        teacherService.deleteTeacher(5L);

        verify(teacherRepository).delete(teacher);
    }

    @Test
    void getQualificationsThrowsWhenTeacherNotFound() {
        when(teacherRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> teacherService.getQualifications(9L));
    }

    @Test
    void getSpecialitiesThrowsWhenTeacherNotFound() {
        when(teacherRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> teacherService.getSpecialities(9L));
    }

    @Test
    void addQualificationAppendsToTeacher() {
        Teacher teacher = new Teacher();
        when(teacherRepository.findById(3L)).thenReturn(Optional.of(teacher));
        when(teacherRepository.save(teacher)).thenReturn(teacher);

        TeacherQualificationDto dto = new TeacherQualificationDto(
                "BSc", "UCT", "Physics", "2015");

        TeacherQualification saved = teacherService.addQualification(3L, dto);

        assertEquals("BSc", saved.getQualification());
        assertEquals(1, teacher.getQualifications().size());
        assertTrue(teacher.getQualifications().contains(saved));
        assertSame(teacher, saved.getTeacher());
    }

    @Test
    void replaceQualificationsReplacesExistingList() {
        Teacher teacher = new Teacher();
        TeacherQualification old = new TeacherQualification();
        old.setTeacher(teacher);
        old.setQualification("Old");
        teacher.getQualifications().add(old);
        when(teacherRepository.findById(3L)).thenReturn(Optional.of(teacher));
        when(teacherRepository.save(teacher)).thenReturn(teacher);

        List<TeacherQualification> result = teacherService.replaceQualifications(3L, List.of(
                new TeacherQualificationDto("MSc", "Wits", "Maths", "2020")));

        assertEquals(1, result.size());
        assertEquals("MSc", result.get(0).getQualification());
        assertFalse(teacher.getQualifications().contains(old));
    }

    @Test
    void getSpecialitiesReturnsEmptyListForNewTeacher() {
        Teacher teacher = new Teacher();
        when(teacherRepository.findById(3L)).thenReturn(Optional.of(teacher));

        assertTrue(teacherService.getSpecialities(3L).isEmpty());
    }

    @Test
    void replaceSpecialitiesThrowsWhenTeacherNotFound() {
        when(teacherRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> teacherService.replaceSpecialities(9L, List.of()));
    }
}
