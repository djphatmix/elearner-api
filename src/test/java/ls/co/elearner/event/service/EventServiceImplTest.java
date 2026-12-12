package ls.co.elearner.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.event.dto.CreateEventRequest;
import ls.co.elearner.event.entity.Event;
import ls.co.elearner.event.enums.EventCategory;
import ls.co.elearner.event.repository.EventRepository;
import ls.co.elearner.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class EventServiceImplTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private EventServiceImpl eventService;

    @Test
    void createEvent_defaultsEndDateToStartDateWhenMissing() {
        LocalDate start = LocalDate.of(2025, 3, 10);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Event saved = eventService.createEvent(
                new CreateEventRequest(1L, "Sports Day", EventCategory.SPORTS_CULTURAL, start, null, null));

        assertEquals(start, saved.getStartDate());
        assertEquals(start, saved.getEndDate());
        assertEquals(1L, saved.getAccountId());
        verify(accountService).getAccount(1L);
    }

    @Test
    void createEvent_rejectsEndDateBeforeStartDate() {
        CreateEventRequest request = new CreateEventRequest(1L, "Exams", EventCategory.EXAM,
                LocalDate.of(2025, 4, 11), LocalDate.of(2025, 1, 15), null);

        ApiException ex = assertThrows(ApiException.class, () -> eventService.createEvent(request));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEvent_propagatesNotFoundWhenAccountMissing() {
        doThrow(new ApiException("Account not found", HttpStatus.NOT_FOUND))
                .when(accountService).getAccount(99L);
        CreateEventRequest request = new CreateEventRequest(99L, "Holiday", EventCategory.HOLIDAY,
                LocalDate.of(2025, 1, 1), null, null);

        ApiException ex = assertThrows(ApiException.class, () -> eventService.createEvent(request));
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void getEvent_returnsEventWhenFound() {
        Event event = new Event();
        event.setTitle("Meeting");
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertEquals("Meeting", eventService.getEvent(1L).getTitle());
    }

    @Test
    void getEvent_throwsNotFoundWhenMissing() {
        when(eventRepository.findById(1L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> eventService.getEvent(1L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void listEvents_queriesByAccountWithPageable() {
        Event event = new Event();
        event.setTitle("Exams");
        Pageable pageable = PageRequest.of(0, 10, Sort.by("startDate"));
        when(eventRepository.findByAccountId(eq(1L), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(event), pageable, 1));

        Page<Event> page = eventService.listEvents(1L, pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("Exams", page.getContent().get(0).getTitle());
        verify(eventRepository).findByAccountId(1L, pageable);
    }
}
