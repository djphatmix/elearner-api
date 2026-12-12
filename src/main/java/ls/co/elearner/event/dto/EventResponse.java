package ls.co.elearner.event.dto;

import java.time.LocalDate;
import ls.co.elearner.event.enums.EventCategory;

public record EventResponse(
        Long id,
        Long accountId,
        String title,
        EventCategory category,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}
