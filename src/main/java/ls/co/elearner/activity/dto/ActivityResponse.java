package ls.co.elearner.activity.dto;

import java.time.Instant;

public record ActivityResponse(
        Long id,
        String userName,
        String action,
        String subject,
        Instant occurredAt
) {
}
