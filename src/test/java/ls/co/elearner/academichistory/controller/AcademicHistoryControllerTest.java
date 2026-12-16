package ls.co.elearner.academichistory.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.academichistory.service.AcademicHistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AcademicHistoryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class AcademicHistoryControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"previousSchoolName":"Sunrise Primary","previousSchoolContactNumber":"0821234567","lastGradeAttended":"Grade 4","academicAverage":72.5}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AcademicHistoryService academicHistoryService;

    @Test
    void addAcademicHistoryReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/learners/1/academic-history")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void addAcademicHistoryRejectsAverageOutOfRange() throws Exception {
        mockMvc.perform(post("/api/learners/1/academic-history")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("72.5", "150")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAcademicHistoryReturnsOkWithEmptyBodyWhenMissing() throws Exception {
        when(academicHistoryService.findAcademicHistoryByLearnerId(anyLong())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/learners/1/academic-history"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    void deleteAcademicHistoryReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/learners/1/academic-history"))
                .andExpect(status().isNoContent());
        verify(academicHistoryService).deleteAcademicHistory(1L);
    }

    @Test
    void duplicateAcademicHistoryReturnsConflict() throws Exception {
        doThrow(new ApiException("Learner already has an academic history", HttpStatus.CONFLICT))
                .when(academicHistoryService).addAcademicHistory(anyLong(), any());

        mockMvc.perform(post("/api/learners/1/academic-history")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isConflict());
    }
}
