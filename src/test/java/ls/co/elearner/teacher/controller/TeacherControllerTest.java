package ls.co.elearner.teacher.controller;

import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.entity.TeacherQualification;
import ls.co.elearner.teacher.entity.TeacherSpeciality;
import ls.co.elearner.teacher.service.TeacherService;
import ls.co.elearner.grade.service.GradeService;
import java.util.List;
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
import static org.mockito.ArgumentMatchers.eq;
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
             "emailAddress":"thandi@school.test","identificationType":"ID","identificationNumber":"9001015800088","contactNumber":"0821234567"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TeacherService teacherService;

    @MockBean
    private GradeService gradeService;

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

    @Test
    void getQualificationsReturnsList() throws Exception {
        TeacherQualification qualification = new TeacherQualification();
        qualification.setId(1L);
        qualification.setQualification("BEd");
        qualification.setInstitution("UCT");
        qualification.setFieldOfStudy("Mathematics");
        qualification.setYearCompleted("2015");
        when(teacherService.getQualifications(4L)).thenReturn(List.of(qualification));

        mockMvc.perform(get("/api/teachers/4/qualifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].qualification").value("BEd"))
                .andExpect(jsonPath("$[0].institution").value("UCT"));
    }

    @Test
    void getQualificationsForUnknownTeacherReturnsNotFound() throws Exception {
        when(teacherService.getQualifications(9L))
                .thenThrow(new ApiException("Teacher not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/teachers/9/qualifications"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSpecialitiesReturnsList() throws Exception {
        TeacherSpeciality speciality = new TeacherSpeciality();
        speciality.setId(1L);
        Subject subject = new Subject();
        subject.setId(2L);
        speciality.setSubject(subject);
        when(teacherService.getSpecialities(4L)).thenReturn(List.of(speciality));

        mockMvc.perform(get("/api/teachers/4/specialities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectId").value(2));
    }

    @Test
    void getSpecialitiesForUnknownTeacherReturnsNotFound() throws Exception {
        when(teacherService.getSpecialities(9L))
                .thenThrow(new ApiException("Teacher not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/teachers/9/specialities"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addQualificationReturnsCreated() throws Exception {
        TeacherQualification qualification = new TeacherQualification();
        qualification.setId(7L);
        qualification.setQualification("PGCE");
        qualification.setInstitution("UNISA");
        when(teacherService.addQualification(eq(4L), any())).thenReturn(qualification);

        mockMvc.perform(post("/api/teachers/4/qualifications")
                        .contentType("application/json")
                        .content("{\"qualification\":\"PGCE\",\"institution\":\"UNISA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.qualification").value("PGCE"));
    }

    @Test
    void addQualificationRejectsBlankQualification() throws Exception {
        mockMvc.perform(post("/api/teachers/4/qualifications")
                        .contentType("application/json")
                        .content("{\"qualification\":\"\",\"institution\":\"UNISA\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replaceQualificationsReturnsOk() throws Exception {
        TeacherQualification qualification = new TeacherQualification();
        qualification.setId(8L);
        qualification.setQualification("BEd");
        when(teacherService.replaceQualifications(eq(4L), any())).thenReturn(List.of(qualification));

        mockMvc.perform(put("/api/teachers/4/qualifications")
                        .contentType("application/json")
                        .content("[{\"qualification\":\"BEd\",\"institution\":\"UCT\"}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].qualification").value("BEd"));
    }

    @Test
    void replaceSpecialitiesReturnsOk() throws Exception {
        TeacherSpeciality speciality = new TeacherSpeciality();
        Subject subject = new Subject();
        subject.setId(3L);
        speciality.setSubject(subject);
        when(teacherService.replaceSpecialities(eq(4L), any())).thenReturn(List.of(speciality));

        mockMvc.perform(put("/api/teachers/4/specialities")
                        .contentType("application/json")
                        .content("[{\"subjectId\":3,\"gradeIds\":[1,2]}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectId").value(3));
    }
}
