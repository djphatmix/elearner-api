package ls.co.elearner.event.service;

import java.time.Instant;
import java.time.LocalDate;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.event.dto.CreateEventRequest;
import ls.co.elearner.event.entity.Event;
import ls.co.elearner.event.mapper.EventMapper;
import ls.co.elearner.event.repository.EventRepository;
import ls.co.elearner.exception.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final AccountService accountService;

    public EventServiceImpl(EventRepository eventRepository, AccountService accountService) {
        this.eventRepository = eventRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional
    public Event createEvent(CreateEventRequest request) {
        accountService.getAccount(request.accountId());
        LocalDate endDate = request.endDate() == null ? request.startDate() : request.endDate();
        if (endDate.isBefore(request.startDate())) {
            throw new ApiException("Event end date cannot be before start date", HttpStatus.BAD_REQUEST);
        }
        return eventRepository.save(EventMapper.toEntity(request, endDate));
    }

    @Override
    @Transactional(readOnly = true)
    public Event getEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ApiException("Event not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Event> listEvents(Long accountId, Pageable pageable) {
        return eventRepository.findByAccountId(accountId, pageable);
    }

    @Override
    @Transactional
    public Event updateEvent(Long id, CreateEventRequest request) {
        Event event = getEvent(id);
        accountService.getAccount(request.accountId());
        LocalDate endDate = request.endDate() == null ? request.startDate() : request.endDate();
        if (endDate.isBefore(request.startDate())) {
            throw new ApiException("Event end date cannot be before start date", HttpStatus.BAD_REQUEST);
        }
        event.setAccountId(request.accountId());
        event.setTitle(request.title());
        event.setCategory(request.category());
        event.setStartDate(request.startDate());
        event.setEndDate(endDate);
        event.setDescription(request.description());
        event.setUpdatedAt(Instant.now());
        return eventRepository.save(event);
    }

    @Override
    @Transactional
    public void deleteEvent(Long id) {
        eventRepository.delete(getEvent(id));
    }
}
