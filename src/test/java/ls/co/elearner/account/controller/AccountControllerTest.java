package ls.co.elearner.account.controller;

import ls.co.elearner.account.dto.AccountDetailResponse;
import ls.co.elearner.auth.security.JwtAuthenticationFilter;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.auth.security.SecurityConfig;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.account.service.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class})
@WithMockUser(roles = "SUPER_ADMIN")
class AccountControllerTest {

    private static final String VALID_BODY = """
            {
              "administrator": {"firstName": "Jane", "lastName": "Dlamini", "identificationType": "ID", "identificationNumber": "9001015800088", "contactNumber": "+26650000000", "emailAddress": "jane@school.test"},
              "school": {"name": "Riverside Primary", "type": "PRIMARY"}
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AccountService accountService;

    @Test
    void createsAccountAndReturnsIt() throws Exception {
        when(accountService.createAccount(any())).thenReturn(new AccountDetailResponse(
                "1", "Riverside Primary", AccountStatus.ACTIVE, null, null, "00001"));

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("1"))
                .andExpect(jsonPath("$.name").value("Riverside Primary"))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"));
    }

    @Test
    void answersWithTheErrorShapeWhenTheSchoolNameIsMissing() throws Exception {
        String bodyWithoutSchoolName = VALID_BODY.replace("\"name\": \"Riverside Primary\"", "\"name\": \" \"");

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(bodyWithoutSchoolName))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("School name is required"));
    }
}
