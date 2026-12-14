package ls.co.elearner.nextofkin.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.nextofkin.entity.NextOfKin;
import ls.co.elearner.nextofkin.entity.NextOfKinRelationship;
import ls.co.elearner.nextofkin.service.NextOfKinService;
import ls.co.elearner.profile.entity.Profile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(NextOfKinController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class NextOfKinControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"fullName":"Jane Doe","relationship":"MOTHER","contactNumber":"0821234567"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NextOfKinService nextOfKinService;

    @Test
    void addNextOfKinReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/learners/1/next-of-kin")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void addNextOfKinRejectsInvalidRelationship() throws Exception {
        mockMvc.perform(post("/api/learners/1/next-of-kin")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("MOTHER", "GRANDMA")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listNextOfKinReturnsOk() throws Exception {
        when(nextOfKinService.listNextOfKin(1L)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/learners/1/next-of-kin"))
                .andExpect(status().isOk());
    }

    @Test
    void listNextOfKinIncludesLearnerFieldsWithoutExtraCall() throws Exception {
        Profile profile = new Profile();
        profile.setFirstName("Jane");
        profile.setLastName("Learner");

        Learner learner = new Learner();
        learner.setId(1L);
        learner.setProfile(profile);

        NextOfKin kin = new NextOfKin();
        kin.setId(10L);
        kin.setLearner(learner);
        kin.setFullName("John Doe");
        kin.setRelationship(NextOfKinRelationship.FATHER);
        kin.setContactNumber("0821234567");

        when(nextOfKinService.listNextOfKin(1L)).thenReturn(List.of(kin));

        mockMvc.perform(get("/api/learners/1/next-of-kin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].learnerId").value(1))
                .andExpect(jsonPath("$[0].learnerFirstName").value("Jane"))
                .andExpect(jsonPath("$[0].learnerLastName").value("Learner"))
                .andExpect(jsonPath("$[0].fullName").value("John Doe"));
    }

    @Test
    void deleteNextOfKinReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/learners/1/next-of-kin/10"))
                .andExpect(status().isNoContent());
        verify(nextOfKinService).deleteNextOfKin(1L, 10L);
    }

    @Test
    void deleteUnknownNextOfKinReturnsNotFound() throws Exception {
        doThrow(new ApiException("Next of kin not found", HttpStatus.NOT_FOUND))
                .when(nextOfKinService).deleteNextOfKin(anyLong(), anyLong());

        mockMvc.perform(delete("/api/learners/1/next-of-kin/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateNextOfKinReturnsOk() throws Exception {
        mockMvc.perform(put("/api/learners/1/next-of-kin/10")
                        .contentType("application/json")
                        .content("{\"fullName\":\"Jane Updated\"}"))
                .andExpect(status().isOk());
        verify(nextOfKinService).updateNextOfKin(any(), any(), any());
    }
}
