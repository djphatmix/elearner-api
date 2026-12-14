package ls.co.elearner.period.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalTime;
import java.util.List;
import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.period.entity.Period;
import ls.co.elearner.period.entity.PeriodType;
import ls.co.elearner.period.service.PeriodService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PeriodController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class PeriodControllerTest {

    private static final String VALID_BODY = """
            {"accountId":1,"name":"Period 1","periodType":"LESSON","startTime":"08:00","endTime":"08:45"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PeriodService periodService;

    @Test
    void createPeriodReturnsCreated() throws Exception {
        when(periodService.createPeriod(any())).thenReturn(buildPeriod(1L));

        mockMvc.perform(post("/api/periods")
                        .contentType("application/json")
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Period 1"))
                .andExpect(jsonPath("$.periodType").value("LESSON"));
    }

    @Test
    void createPeriodRejectsMissingAccountId() throws Exception {
        mockMvc.perform(post("/api/periods")
                        .contentType("application/json")
                        .content(VALID_BODY.replace("\"accountId\":1,", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPeriodRejectsInvalidPeriodType() throws Exception {
        mockMvc.perform(post("/api/periods")
                        .contentType("application/json")
                        .content(VALID_BODY.replace("LESSON", "RECESS")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPeriodReturnsConflictWhenOverlapping() throws Exception {
        when(periodService.createPeriod(any()))
                .thenThrow(new ApiException("Period times overlap with an existing period", HttpStatus.CONFLICT));

        mockMvc.perform(post("/api/periods")
                        .contentType("application/json")
                        .content(VALID_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void listPeriodsPassesAccountIdToService() throws Exception {
        when(periodService.listPeriods(anyLong())).thenReturn(List.of(buildPeriod(1L)));

        mockMvc.perform(get("/api/periods").param("accountId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].accountId").value(1));
        verify(periodService).listPeriods(1L);
    }

    @Test
    void listPeriodsRejectsMissingAccountId() throws Exception {
        mockMvc.perform(get("/api/periods"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPeriodReturnsNotFoundWhenMissing() throws Exception {
        when(periodService.getPeriod(99L))
                .thenThrow(new ApiException("Period not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/periods/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatePeriodReturnsOk() throws Exception {
        when(periodService.updatePeriod(any(), any())).thenReturn(buildPeriod(1L));

        mockMvc.perform(put("/api/periods/1")
                        .contentType("application/json")
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void deletePeriodReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/periods/1").param("accountId", "1"))
                .andExpect(status().isNoContent());
        verify(periodService).deletePeriod(1L, 1L);
    }

    @Test
    void deletePeriodRejectsMissingAccountId() throws Exception {
        mockMvc.perform(delete("/api/periods/1"))
                .andExpect(status().isBadRequest());
    }

    private static Period buildPeriod(Long id) {
        Period period = new Period();
        period.setId(id);
        period.setAccountId(1L);
        period.setName("Period 1");
        period.setPeriodType(PeriodType.LESSON);
        period.setStartTime(LocalTime.of(8, 0));
        period.setEndTime(LocalTime.of(8, 45));
        return period;
    }
}
