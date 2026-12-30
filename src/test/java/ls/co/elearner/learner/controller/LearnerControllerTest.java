package ls.co.elearner.learner.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LearnerController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class LearnerControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"accountId":1,"firstName":"Thandi","lastName":"Mokoena",
             "emailAddress":"thandi@school.test","identificationType":"ID","identificationNumber":"9001015800088","contactNumber":"0821234567"}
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
        when(learnerService.addLearner(any()))
                .thenThrow(new ApiException("\"learner@school.test\" is already registered to another user", HttpStatus.CONFLICT));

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

    @Test
    void listAllocationsReturnsLearnerGroupAndGrade() throws Exception {
        Learner assigned = new Learner();
        assigned.setId(3L);
        Grade grade = new Grade();
        grade.setId(7L);
        Group group = new Group();
        group.setId(11L);
        group.setGrade(grade);
        assigned.setGroup(group);

        Learner unassigned = new Learner();
        unassigned.setId(4L);

        when(learnerService.listAllocations(2L)).thenReturn(List.of(assigned, unassigned));

        mockMvc.perform(get("/api/learners/allocation").param("accountId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].learnerId").value(3))
                .andExpect(jsonPath("$[0].groupId").value(11))
                .andExpect(jsonPath("$[0].gradeId").value(7))
                .andExpect(jsonPath("$[1].learnerId").value(4))
                .andExpect(jsonPath("$[1].groupId").doesNotExist())
                .andExpect(jsonPath("$[1].gradeId").doesNotExist());
    }

    @Test
    void listAllocationsRequiresAccountId() throws Exception {
        mockMvc.perform(get("/api/learners/allocation"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void allocateLearnersReturnsOk() throws Exception {
        mockMvc.perform(put("/api/learners/allocation")
                        .contentType("application/json")
                        .content("""
                                {"allocations":[{"learnerId":3,"groupId":11}],"performedBy":"admin"}
                                """))
                .andExpect(status().isOk());
        verify(learnerService).allocateLearners(any());
    }

    @Test
    void allocateLearnersRejectsEmptyAllocations() throws Exception {
        mockMvc.perform(put("/api/learners/allocation")
                        .contentType("application/json")
                        .content("{\"allocations\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
