package ls.co.elearner.announcement.dto;

import jakarta.validation.constraints.NotNull;

public record CreateAnnouncementRequest(
        @NotNull Long classId,
        String title,
        String body
) {
}
