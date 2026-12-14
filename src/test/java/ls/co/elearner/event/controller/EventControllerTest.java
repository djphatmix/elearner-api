package ls.co.elearner.event.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.event.entity.Event;
import ls.co.elearner.event.enums.EventCategory;
import ls.co.elearner.event.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class EventControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"accountId":1,"title":"Open Day","category":"MEETING","startDate":"2025-03-01","endDate":"2025-03-02","description":"Annual open day"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EventService eventService;

    @Test
    void createEventReturnsCreated() throws Exception {
        when(eventService.createEvent(any())).thenReturn(buildEvent(1L));

        mockMvc.perform(post("/api/events")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.accountId").value(1))
                .andExpect(jsonPath("$.title").value("Open Day"))
                .andExpect(jsonPath("$.category").value("MEETING"));
    }

    @Test
    void createEventRejectsBlankTitle() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("Open Day", " ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createEventRejectsMissingAccountId() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("\"accountId\":1,", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listEventsReturnsPagedEventsForAccount() throws Exception {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("startDate"));
        when(eventService.listEvents(eq(1L), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(buildEvent(1L)), pageable, 1));

        mockMvc.perform(get("/api/events").param("accountId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].id").value(1))
                .andExpect(jsonPath("$.events[0].title").value("Open Day"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(10));
    }

    @Test
    void getEventReturnsEvent() throws Exception {
        when(eventService.getEvent(1L)).thenReturn(buildEvent(1L));

        mockMvc.perform(get("/api/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Open Day"));
    }

    private Event buildEvent(Long id) {
        Event event = new Event();
        event.setId(id);
        event.setAccountId(1L);
        event.setTitle("Open Day");
        event.setCategory(EventCategory.MEETING);
        event.setStartDate(LocalDate.of(2025, 3, 1));
        event.setEndDate(LocalDate.of(2025, 3, 2));
        event.setDescription("Annual open day");
        return event;
    }
}
