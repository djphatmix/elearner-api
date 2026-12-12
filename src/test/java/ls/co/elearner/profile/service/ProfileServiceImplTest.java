package ls.co.elearner.profile.service;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfileServiceImplTest {

    private ProfileRepository profileRepository;
    private ProfileServiceImpl profileService;

    @BeforeEach
    void setUp() {
        profileRepository = mock(ProfileRepository.class);
        profileService = new ProfileServiceImpl(profileRepository, new BCryptPasswordEncoder());
    }

    @Test
    void createsAdministratorProfileWithNormalisedEmailAndAdminRole() {
        Account account = new Account();
        Instant createdAt = Instant.now();
        FirstAdministratorRequest request = new FirstAdministratorRequest("Jane", "Dlamini", "", "Jane@School.test");

        profileService.createProfile(account, request, Role.ADMIN, createdAt);

        ArgumentCaptor<Profile> savedProfile = ArgumentCaptor.forClass(Profile.class);
        verify(profileRepository).save(savedProfile.capture());
        assertEquals("jane@school.test", savedProfile.getValue().getEmailAddress());
        assertEquals("Jane", savedProfile.getValue().getFirstName());
        assertSame(account, savedProfile.getValue().getAccount());
        assertEquals(Role.ADMIN, savedProfile.getValue().getRole());
        assertNull(savedProfile.getValue().getPasswordHash());
    }

    @Test
    void rejectsEmailAddressAlreadyRegisteredAfterNormalisation() {
        when(profileRepository.existsByEmailAddress("jane@school.test")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class,
                () -> profileService.checkIfEmailAddressAlreadyExists("Jane@School.test"));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        assertEquals("\"jane@school.test\" is already registered to another user", exception.getMessage());
        verify(profileRepository, never()).save(any(Profile.class));
    }
}
