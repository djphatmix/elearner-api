package ls.co.elearner.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.notification.entity.Notification;

public record AdminNoticeRequest(
        @NotNull Notification.Scope scope,
        Long gradeId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank String body
) {
}
