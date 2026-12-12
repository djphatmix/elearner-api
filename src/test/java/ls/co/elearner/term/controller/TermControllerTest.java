package ls.co.elearner.term.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.service.TermService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TermController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class TermControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"accountId":4,"name":"Term 1","year":2025,"startDate":"2025-01-15","endDate":"2025-04-10"}
            """;

    private static final String VALID_UPDATE_BODY = """
            {"accountId":4,"name":"Term 1 Updated","year":2025,"startDate":"2025-01-15","endDate":"2025-04-10"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TermService termService;

    @Test
    void createTermReturnsCreated() throws Exception {
        Term term = buildTerm(1L, "Term 1", 2025, LocalDate.of(2025, 1, 15), LocalDate.of(2025, 4, 10).atTime(23, 59, 59, 999_000_000));
        when(termService.createTerm(any())).thenReturn(term);

        mockMvc.perform(post("/api/terms")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Term 1"))
                .andExpect(jsonPath("$.year").value(2025));
    }

    @Test
    void createTermRejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/terms")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("Term 1", " ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTermRejectsMissingYear() throws Exception {
        mockMvc.perform(post("/api/terms")
                        .contentType("application/json")
                        .content("{\"name\":\"Term 1\",\"startDate\":\"2025-01-15\",\"endDate\":\"2025-04-10\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTermReturnsConflictWhenDatesOverlap() throws Exception {
        doThrow(new ApiException("Term dates overlap with an existing term", HttpStatus.CONFLICT))
                .when(termService).createTerm(any());

        mockMvc.perform(post("/api/terms")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void listTermsRequiresAccountId() throws Exception {
        mockMvc.perform(get("/api/terms"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listTermsReturnsAllWhenYearNotProvided() throws Exception {
        when(termService.listTerms(eq(4L), eq(null))).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/terms").param("accountId", "4"))
                .andExpect(status().isOk());
        verify(termService).listTerms(4L, null);
    }

    @Test
    void listTermsFiltersByYear() throws Exception {
        Term term = buildTerm(1L, "Term 1", 2025, LocalDate.of(2025, 1, 15), LocalDate.of(2025, 4, 10).atTime(23, 59, 59, 999_000_000));
        when(termService.listTerms(eq(4L), eq(2025))).thenReturn(List.of(term));

        mockMvc.perform(get("/api/terms").param("accountId", "4").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Term 1"))
                .andExpect(jsonPath("$[0].year").value(2025));
    }

    @Test
    void updateTermReturnsOk() throws Exception {
        Term term = buildTerm(1L, "Term 1 Updated", 2025, LocalDate.of(2025, 1, 15), LocalDate.of(2025, 4, 10).atTime(23, 59, 59, 999_000_000));
        when(termService.updateTerm(eq(1L), any())).thenReturn(term);

        mockMvc.perform(put("/api/terms/1")
                        .contentType("application/json")
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Term 1 Updated"));
    }

    @Test
    void updateTermRejectsBlankName() throws Exception {
        mockMvc.perform(put("/api/terms/1")
                        .contentType("application/json")
                        .content(VALID_UPDATE_BODY.replace("Term 1 Updated", " ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateTermReturnsForbiddenForOtherAccount() throws Exception {
        doThrow(new ApiException("You can only modify your own terms", HttpStatus.FORBIDDEN))
                .when(termService).updateTerm(eq(1L), any());

        mockMvc.perform(put("/api/terms/1")
                        .contentType("application/json")
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteTermReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/terms/1").param("accountId", "4"))
                .andExpect(status().isNoContent());
        verify(termService).deleteTerm(1L, 4L);
    }

    @Test
    void deleteTermRequiresAccountId() throws Exception {
        mockMvc.perform(delete("/api/terms/1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteTermReturnsForbiddenForOtherAccount() throws Exception {
        doThrow(new ApiException("You can only modify your own terms", HttpStatus.FORBIDDEN))
                .when(termService).deleteTerm(eq(1L), eq(9L));

        mockMvc.perform(delete("/api/terms/1").param("accountId", "9"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getTermReturnsOk() throws Exception {
        Term term = buildTerm(1L, "Term 1", 2025, LocalDate.of(2025, 1, 15), LocalDate.of(2025, 4, 10).atTime(23, 59, 59, 999_000_000));
        when(termService.getTerm(1L)).thenReturn(term);

        mockMvc.perform(get("/api/terms/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.startDate").value("2025-01-15"))
                .andExpect(jsonPath("$.endDate").value("2025-04-10T23:59:59.999"));
    }

    @Test
    void getUnknownTermReturnsNotFound() throws Exception {
        doThrow(new ApiException("Term not found", HttpStatus.NOT_FOUND))
                .when(termService).getTerm(anyLong());

        mockMvc.perform(get("/api/terms/99"))
                .andExpect(status().isNotFound());
    }

    private static Term buildTerm(Long id, String name, Integer year, LocalDate startDate, LocalDateTime endDate) {
        Term term = new Term();
        term.setId(id);
        term.setName(name);
        term.setYear(year);
        term.setStartDate(startDate);
        term.setEndDate(endDate);
        return term;
    }
}
