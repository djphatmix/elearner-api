package ls.co.elearner.auth.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.auth.dto.ChangePasswordRequest;
import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResult;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.service.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private ProfileService profileService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenService jwtTokenService;
    @InjectMocks
    private AuthServiceImpl authService;

    private Profile profile;
    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setId(10L);

        profile = new Profile();
        profile.setId(1L);
        profile.setEmailAddress("learner@example.com");
        profile.setFirstName("Ada");
        profile.setLastName("Lovelace");
        profile.setRole(Role.LEARNER);
        profile.setPassword("encoded");
        profile.setStatus(AccountStatus.ACTIVE);
        profile.setAccount(account);
    }

    @Test
    void loginRecordsLastLoginOnProfile() {
        when(profileService.findByEmailAddress("learner@example.com")).thenReturn(Optional.of(profile));
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(jwtTokenService.issue(any(AuthenticatedUser.class), anyBoolean())).thenReturn("token");

        Instant before = Instant.now();
        LoginResult result = authService.login(new LoginRequest("learner@example.com", "secret"));
        Instant after = Instant.now();

        assertThat(profile.getLastLogin()).isNotNull();
        assertThat(profile.getLastLogin()).isBetween(before.minus(1, ChronoUnit.SECONDS), after.plus(1, ChronoUnit.SECONDS));
        verify(profileService).saveProfile(profile);
        assertThat(result.token()).isEqualTo("token");
    }

    @Test
    void failedLoginDoesNotRecordLastLogin() {
        when(profileService.findByEmailAddress("learner@example.com")).thenReturn(Optional.of(profile));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("learner@example.com", "wrong")))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(profile.getLastLogin()).isNull();
        assertThat(account.getLastLogin()).isNull();
        verify(profileService, never()).saveProfile(any());
    }

    @Test
    void changePasswordDoesNotRecordLastLogin() {
        profile.setStatus(AccountStatus.PENDING);
        profile.setMustChangePassword(true);
        AuthenticatedUser caller = new AuthenticatedUser(1L, 10L, "learner@example.com", Role.LEARNER);
        when(profileService.getProfile(1L)).thenReturn(profile);
        when(passwordEncoder.encode("NewPass1!")).thenReturn("newEncoded");
        when(jwtTokenService.issue(any(AuthenticatedUser.class), anyBoolean())).thenReturn("token");

        authService.changePassword(caller, new ChangePasswordRequest("NewPass1!", "NewPass1!"));

        assertThat(profile.getLastLogin()).isNull();
        assertThat(account.getLastLogin()).isNull();
    }
}
