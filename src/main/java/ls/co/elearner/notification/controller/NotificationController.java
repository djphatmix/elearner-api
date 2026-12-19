package ls.co.elearner.notification.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.notification.dto.AdminNoticeRequest;
import ls.co.elearner.notification.dto.NotificationResponse;
import ls.co.elearner.notification.entity.Notification;
import ls.co.elearner.notification.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Page<NotificationResponse> list(@RequestParam(required = false) Notification.Kind kind,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return notificationService.list(AuthContext.get(), kind, page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", notificationService.unreadCount(AuthContext.get()));
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(AuthContext.get(), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        notificationService.markAllRead(AuthContext.get());
    }

    @PostMapping("/admin/notices")
    @ResponseStatus(HttpStatus.CREATED)
    public void sendAdminNotice(@Valid @RequestBody AdminNoticeRequest request) {
        notificationService.sendAdminNotice(AuthContext.get(), request);
    }
}
