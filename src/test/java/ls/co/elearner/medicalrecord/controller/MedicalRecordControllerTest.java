package ls.co.elearner.medicalrecord.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.medicalrecord.service.MedicalRecordService;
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

@WebMvcTest(MedicalRecordController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class MedicalRecordControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"bloodType":"O_POSITIVE","allergies":"Peanuts","doctorName":"Dr Smith","doctorContactNumber":"0821234567"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MedicalRecordService medicalRecordService;

    @Test
    void addMedicalRecordReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/learners/1/medical-records")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void addMedicalRecordRejectsInvalidBloodType() throws Exception {
        mockMvc.perform(post("/api/learners/1/medical-records")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("O_POSITIVE", "NOT_A_TYPE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMedicalRecordReturnsOkWithEmptyBodyWhenMissing() throws Exception {
        when(medicalRecordService.findMedicalRecordByLearnerId(anyLong())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/learners/1/medical-records"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    void deleteMedicalRecordReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/learners/1/medical-records"))
                .andExpect(status().isNoContent());
        verify(medicalRecordService).deleteMedicalRecord(1L);
    }

    @Test
    void duplicateMedicalRecordReturnsConflict() throws Exception {
        doThrow(new ApiException("Learner already has a medical record", HttpStatus.CONFLICT))
                .when(medicalRecordService).addMedicalRecord(anyLong(), any());

        mockMvc.perform(post("/api/learners/1/medical-records")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isConflict());
    }
}
