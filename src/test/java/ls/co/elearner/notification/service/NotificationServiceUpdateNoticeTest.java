package ls.co.elearner.notification.service;

import ls.co.elearner.exception.ApiException;
import ls.co.elearner.notification.entity.Notification;
import ls.co.elearner.notification.repository.NotificationRepository;
import ls.co.elearner.profile.entity.Profile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceUpdateNoticeTest {

    private static final Long AUTHOR_ID = 1L;
    private static final Long OTHER_ID = 2L;
    private static final Long REFERENCE = 77L;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService service;

    @Test
    void authorUpdatesEveryRowOfAClassNotice() {
        Notification first = row(1L, AUTHOR_ID, Notification.Scope.CLASS);
        Notification second = row(2L, AUTHOR_ID, Notification.Scope.CLASS);
        stubRows(List.of(first, second));

        List<Notification> updated = service.updateNotice(AUTHOR_ID, REFERENCE, "New title", "New body");

        assertEquals(2, updated.size());
        updated.forEach(n -> {
            assertEquals("New title", n.getTitle());
            assertEquals("New body", n.getBody());
            assertTrue(n.getUpdatedAt() != null);
        });
    }

    @Test
    void authorUpdatesTeachersNotice() {
        Notification row = row(1L, AUTHOR_ID, Notification.Scope.TEACHERS);
        stubRows(List.of(row));

        List<Notification> updated = service.updateNotice(AUTHOR_ID, REFERENCE, "T", "B");

        assertEquals(1, updated.size());
        assertEquals("T", updated.get(0).getTitle());
        assertEquals("B", updated.get(0).getBody());
    }

    @Test
    void authorUpdatesSchoolNotice() {
        Notification row = row(1L, AUTHOR_ID, Notification.Scope.SCHOOL);
        stubRows(List.of(row));

        List<Notification> updated = service.updateNotice(AUTHOR_ID, REFERENCE, "S", "Body");

        assertEquals("S", updated.get(0).getTitle());
        assertEquals("Body", updated.get(0).getBody());
    }

    @Test
    void nonAuthorCannotUpdateNotice() {
        stubRows(List.of(row(1L, AUTHOR_ID, Notification.Scope.SCHOOL)));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.updateNotice(OTHER_ID, REFERENCE, "t", "b"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
    }

    @Test
    void missingNoticeReturnsNotFound() {
        stubRows(List.of());

        ApiException ex = assertThrows(ApiException.class,
                () -> service.updateNotice(AUTHOR_ID, REFERENCE, "t", "b"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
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
        n.setTitle("Old title");
        n.setBody("Old body");
        return n;
    }
}
