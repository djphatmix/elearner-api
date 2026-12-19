package ls.co.elearner.request.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.request.dto.RequestResponse;
import ls.co.elearner.request.enums.RequestKind;
import ls.co.elearner.request.enums.RequestStatus;
import ls.co.elearner.request.service.RequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RequestController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class RequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RequestService requestService;

    @Test
    void listPendingReturnsPage() throws Exception {
        when(requestService.listPending(any(), anyInt(), anyInt())).thenReturn(
                new org.springframework.data.domain.PageImpl<>(List.of(buildResponse(1L, RequestStatus.PENDING))));

        mockMvc.perform(get("/api/requests/pending").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"));
    }

    @Test
    void getRequestReturnsDetails() throws Exception {
        when(requestService.get(any(), eq(7L))).thenReturn(buildResponse(7L, RequestStatus.PENDING));

        mockMvc.perform(get("/api/requests/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.kind").value("ACCOUNT_CREATION"));
    }

    @Test
    void getRequestNotFoundReturns404() throws Exception {
        when(requestService.get(any(), eq(99L))).thenThrow(new ApiException("Request not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/requests/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Request not found"));
    }

    @Test
    void completeRequestCallsService() throws Exception {
        mockMvc.perform(post("/api/requests/3/complete"))
                .andExpect(status().isOk());

        verify(requestService).complete(any(), eq(3L));
    }

    @Test
    void completeAlreadyResolvedReturnsConflict() throws Exception {
        doThrow(new ApiException("Request has already been resolved", HttpStatus.CONFLICT))
                .when(requestService).complete(any(), anyLong());

        mockMvc.perform(post("/api/requests/3/complete"))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectRequestPassesReason() throws Exception {
        mockMvc.perform(post("/api/requests/5/reject")
                        .contentType("application/json")
                        .content("{\"reason\":\"Duplicate account\"}"))
                .andExpect(status().isOk());

        verify(requestService).reject(any(), eq(5L), eq("Duplicate account"));
    }

    @Test
    void rejectRequestWithBlankReasonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/requests/5/reject")
                        .contentType("application/json")
                        .content("{\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    private RequestResponse buildResponse(Long id, RequestStatus status) {
        return new RequestResponse(
                id,
                RequestKind.ACCOUNT_CREATION,
                status,
                "Jane Doe",
                "jane@example.com",
                null,
                null,
                null,
                Instant.parse("2025-01-15T08:00:00Z"),
                null,
                null,
                null,
                null);
    }
}
