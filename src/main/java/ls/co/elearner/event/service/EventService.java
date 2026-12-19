package ls.co.elearner.event.service;

import ls.co.elearner.event.dto.CreateEventRequest;
import ls.co.elearner.event.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EventService {

    Event createEvent(CreateEventRequest request);

    Event getEvent(Long id);

    Page<Event> listEvents(Long accountId, Pageable pageable);

    Event updateEvent(Long id, CreateEventRequest request);

    void deleteEvent(Long id);
}
