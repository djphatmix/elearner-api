package ls.co.elearner.learner.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.service.LearnerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LearnerController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class LearnerControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"accountId":1,"firstName":"Thandi","lastName":"Mokoena",
             "emailAddress":"thandi@school.test","contactNumber":"0821234567"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LearnerService learnerService;

    @Test
    void addLearnerReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/learners")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void addLearnerRejectsInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/learners")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("thandi@school.test", "not-an-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteLearnerReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/learners/5"))
                .andExpect(status().isNoContent());
        verify(learnerService).deleteLearner(5L);
    }

    @Test
    void deleteUnknownLearnerReturnsNotFound() throws Exception {
        doThrow(new ApiException("Learner not found", HttpStatus.NOT_FOUND))
                .when(learnerService).deleteLearner(anyLong());

        mockMvc.perform(delete("/api/learners/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailAddressReturnsConflict() throws Exception {
        doThrow(new ApiException("\"learner@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(learnerService).addLearner(any());

        mockMvc.perform(post("/api/learners")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void listLearnersRequiresAccountId() throws Exception {
        mockMvc.perform(get("/api/learners"))
                .andExpect(status().isBadRequest());
    }
}
