package ls.co.elearner.event.mapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ls.co.elearner.event.dto.CreateEventRequest;
import ls.co.elearner.event.dto.EventPageResponse;
import ls.co.elearner.event.dto.EventResponse;
import ls.co.elearner.event.entity.Event;
import org.springframework.data.domain.Page;

public final class EventMapper {

    private EventMapper() {
    }

    public static EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(), event.getAccountId(), event.getTitle(), event.getCategory(),
                event.getStartDate(), event.getEndDate(), event.getDescription());
    }

    public static EventPageResponse toResponse(Page<Event> page) {
        List<EventResponse> events = page.getContent().stream()
                .map(EventMapper::toResponse)
                .toList();
        return new EventPageResponse(events, page.getTotalElements(),
                page.getNumber(), page.getSize());
    }

    public static Event toEntity(CreateEventRequest request, LocalDate endDate) {
        Instant now = Instant.now();
        Event event = new Event();
        event.setAccountId(request.accountId());
        event.setTitle(request.title());
        event.setCategory(request.category());
        event.setStartDate(request.startDate());
        event.setEndDate(endDate);
        event.setDescription(request.description());
        event.setCreatedAt(now);
        event.setUpdatedAt(now);
        return event;
    }
}
