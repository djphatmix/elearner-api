package ls.co.elearner.announcement.dto;

import java.time.Instant;

public record AnnouncementResponse(
        Long id,
        Long classId,
        String classLabel,
        String title,
        String body,
        String authorName,
        Instant createdAt,
        boolean mine
) {
}
