package ls.co.elearner.event.dto;

import java.util.List;

public record EventPageResponse(
        List<EventResponse> events,
        long total,
        int pageNumber,
        int pageSize
) {
}
