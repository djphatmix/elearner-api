package ls.co.elearner.announcement.service;

import ls.co.elearner.announcement.dto.CreateAnnouncementRequest;
import ls.co.elearner.announcement.dto.UpdateAnnouncementRequest;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.notification.service.NotificationService;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.teacher.service.TeacherService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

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
class AnnouncementServiceTest {

    private static final long TEACHER_ID = 18L;

    @Mock
    private TeacherService teacherService;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AnnouncementService service;

    private final AuthenticatedUser teacher = new AuthenticatedUser(TEACHER_ID, 1L, "t@school.test", Role.TEACHER);

    @Test
    void createRejectsBlankTitleWithoutSaving() {
        CreateAnnouncementRequest request = new CreateAnnouncementRequest(3L, "   ", "Body");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(notificationService, never()).createClassNotice(anyLong(), any(), anyString(), anyString());
    }

    @Test
    void createRejectsBlankMessageWithoutSaving() {
        CreateAnnouncementRequest request = new CreateAnnouncementRequest(3L, "Title", "  ");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(notificationService, never()).createClassNotice(anyLong(), any(), anyString(), anyString());
    }

    @Test
    void createRejectsClassTheTeacherDoesNotTeach() {
        when(teacherService.getOwnTimetable(TEACHER_ID, teacher)).thenReturn(List.of());
        CreateAnnouncementRequest request = new CreateAnnouncementRequest(3L, "Title", "Body");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(notificationService, never()).createClassNotice(anyLong(), any(), anyString(), anyString());
    }

    @Test
    void updateRejectsBlankBodyWithoutSaving() {
        UpdateAnnouncementRequest request = new UpdateAnnouncementRequest("Title", " ");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.update(TEACHER_ID, 5L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(notificationService, never()).updateClassNotice(anyLong(), anyLong(), anyString(), anyString());
    }

    @Test
    void updatePropagatesSenderCheckFromNotificationService() {
        UpdateAnnouncementRequest request = new UpdateAnnouncementRequest("Title", "Body");
        when(notificationService.updateClassNotice(TEACHER_ID, 5L, "Title", "Body"))
                .thenThrow(new ApiException("Only the sender can edit this announcement", HttpStatus.FORBIDDEN));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.update(TEACHER_ID, 5L, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
    }

    @Test
    void deletePropagatesSenderCheckFromNotificationService() {
        doThrow(new ApiException("Only the sender can delete this announcement", HttpStatus.FORBIDDEN))
                .when(notificationService).deleteClassNotice(TEACHER_ID, 5L);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.delete(TEACHER_ID, 5L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
    }
}
