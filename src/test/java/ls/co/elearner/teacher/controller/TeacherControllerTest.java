package ls.co.elearner.teacher.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.service.TeacherService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TeacherController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "ADMIN")
class TeacherControllerTest {

    private static final String VALID_CREATE_BODY = """
            {"accountId":1,"firstName":"Thandi","lastName":"Mokoena",
             "emailAddress":"thandi@school.test","contactNumber":"0821234567"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TeacherService teacherService;

    @Test
    void addTeacherReturnsCreated() throws Exception {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setId(2L);
        profile.setAccount(account);
        profile.setFirstName("Thandi");
        profile.setLastName("Mokoena");
        profile.setEmailAddress("thandi@school.test");
        profile.setContactNumber("0821234567");
        Teacher teacher = new Teacher();
        teacher.setId(3L);
        teacher.setProfile(profile);
        when(teacherService.addTeacher(any())).thenReturn(teacher);

        mockMvc.perform(post("/api/teachers")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void addTeacherRejectsInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/teachers")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY.replace("thandi@school.test", "not-an-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteTeacherReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/teachers/5"))
                .andExpect(status().isNoContent());
        verify(teacherService).deleteTeacher(5L);
    }

    @Test
    void deleteUnknownTeacherReturnsNotFound() throws Exception {
        doThrow(new ApiException("Teacher not found", HttpStatus.NOT_FOUND))
                .when(teacherService).deleteTeacher(anyLong());

        mockMvc.perform(delete("/api/teachers/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailAddressReturnsConflict() throws Exception {
        doThrow(new ApiException("\"teacher@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(teacherService).addTeacher(any());

        mockMvc.perform(post("/api/teachers")
                        .contentType("application/json")
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void listTeachersRequiresAccountId() throws Exception {
        mockMvc.perform(get("/api/teachers"))
                .andExpect(status().isBadRequest());
    }
}
