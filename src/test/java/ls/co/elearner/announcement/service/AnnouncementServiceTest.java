package ls.co.elearner.announcement.service;

import ls.co.elearner.announcement.dto.CreateAnnouncementRequest;
import ls.co.elearner.announcement.entity.Announcement;
import ls.co.elearner.announcement.repository.AnnouncementRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.announcement.dto.UpdateAnnouncementRequest;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {

    private static final long TEACHER_ID = 18L;
    private static final long OTHER_TEACHER_ID = 99L;

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private TeacherService teacherService;

    @Mock
    private ProfileRepository profileRepository;

    @InjectMocks
    private AnnouncementService service;

    private final AuthenticatedUser teacher = new AuthenticatedUser(TEACHER_ID, 1L, "t@school.test", Role.TEACHER);

    @Test
    void createRejectsBlankTitleWithoutSaving() {
        CreateAnnouncementRequest request = new CreateAnnouncementRequest(3L, "   ", "Body");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void createRejectsBlankMessageWithoutSaving() {
        CreateAnnouncementRequest request = new CreateAnnouncementRequest(3L, "Title", "  ");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void createRejectsClassTheTeacherDoesNotTeach() {
        when(teacherService.getOwnTimetable(TEACHER_ID, teacher)).thenReturn(List.of());
        CreateAnnouncementRequest request = new CreateAnnouncementRequest(3L, "Title", "Body");

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void updateRejectsNonAuthorWithoutSaving() {
        Announcement announcement = new Announcement();
        ls.co.elearner.profile.entity.Profile author = new ls.co.elearner.profile.entity.Profile();
        author.setId(OTHER_TEACHER_ID);
        announcement.setAuthor(author);
        when(announcementRepository.findById(5L)).thenReturn(java.util.Optional.of(announcement));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.update(TEACHER_ID, 5L, new UpdateAnnouncementRequest("Title", "Body")));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void updateRejectsBlankBodyWithoutSaving() {
        Announcement announcement = new Announcement();
        ls.co.elearner.profile.entity.Profile author = new ls.co.elearner.profile.entity.Profile();
        author.setId(TEACHER_ID);
        announcement.setAuthor(author);
        when(announcementRepository.findById(5L)).thenReturn(java.util.Optional.of(announcement));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.update(TEACHER_ID, 5L, new UpdateAnnouncementRequest("Title", " ")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void deleteRejectsNonAuthor() {
        Announcement announcement = new Announcement();
        ls.co.elearner.profile.entity.Profile author = new ls.co.elearner.profile.entity.Profile();
        author.setId(OTHER_TEACHER_ID);
        announcement.setAuthor(author);
        when(announcementRepository.findById(5L)).thenReturn(java.util.Optional.of(announcement));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.delete(TEACHER_ID, 5L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(announcementRepository, never()).delete(any());
    }
}
