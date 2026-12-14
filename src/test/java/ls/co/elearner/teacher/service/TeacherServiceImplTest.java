package ls.co.elearner.teacher.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @InjectMocks
    private TeacherServiceImpl teacherService;

    @Test
    void addTeacherRejectsDuplicateEmailAddress() {
        when(accountService.getAccount(1L)).thenReturn(new Account());
        doThrow(new ApiException("\"teacher@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(profileService).checkIfEmailAddressAlreadyExists("teacher@school.test");

        CreateTeacherRequest request = new CreateTeacherRequest(
                1L, "Jane", "Doe", "teacher@school.test", "0821234567");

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
}
