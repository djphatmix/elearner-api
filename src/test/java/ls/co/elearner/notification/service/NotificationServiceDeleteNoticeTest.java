package ls.co.elearner.notification.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.notification.entity.Notification;
import ls.co.elearner.notification.repository.NotificationRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceDeleteNoticeTest {

    private static final Long AUTHOR_ID = 1L;
    private static final Long OTHER_ID = 2L;
    private static final Long REFERENCE = 77L;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService service;

    @Test
    void authorDeletesEveryRowOfAClassNotice() {
        Notification first = row(1L, AUTHOR_ID, Notification.Scope.CLASS);
        Notification second = row(2L, AUTHOR_ID, Notification.Scope.CLASS);
        stubRows(List.of(first, second));

        service.deleteNotice(caller(AUTHOR_ID, Role.TEACHER), REFERENCE);

        verify(notificationRepository).deleteAll(List.of(first, second));
    }

    @Test
    void nonAuthorTeacherCannotDeleteNotice() {
        stubRows(List.of(row(1L, AUTHOR_ID, Notification.Scope.SCHOOL)));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.deleteNotice(caller(OTHER_ID, Role.TEACHER), REFERENCE));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(notificationRepository, never()).deleteAll(anyList());
    }

    @Test
    void adminDeletesAnyNotice() {
        Notification row = row(1L, AUTHOR_ID, Notification.Scope.CLASS);
        stubRows(List.of(row));

        service.deleteNotice(caller(OTHER_ID, Role.ADMIN), REFERENCE);

        verify(notificationRepository).deleteAll(List.of(row));
    }

    @Test
    void superAdminDeletesAnyNotice() {
        Notification row = row(1L, AUTHOR_ID, Notification.Scope.SCHOOL);
        stubRows(List.of(row));

        service.deleteNotice(caller(OTHER_ID, Role.SUPER_ADMIN), REFERENCE);

        verify(notificationRepository).deleteAll(List.of(row));
    }

    @Test
    void unknownReferenceReturnsNotFound() {
        stubRows(List.of());

        ApiException ex = assertThrows(ApiException.class,
                () -> service.deleteNotice(caller(AUTHOR_ID, Role.TEACHER), REFERENCE));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
        verify(notificationRepository, never()).deleteAll(anyList());
    }

    private static AuthenticatedUser caller(Long profileId, Role role) {
        return new AuthenticatedUser(profileId, 1L, "user@example.com", role);
    }

    private void stubRows(List<Notification> rows) {
        when(notificationRepository.findByKindAndReferenceId(
                Notification.Kind.NOTICE, REFERENCE)).thenReturn(rows);
    }

    private static Notification row(Long id, Long senderId, Notification.Scope scope) {
        Profile sender = new Profile();
        sender.setId(senderId);
        Notification n = new Notification();
        n.setId(id);
        n.setSender(sender);
        n.setScope(scope);
        return n;
    }
}
