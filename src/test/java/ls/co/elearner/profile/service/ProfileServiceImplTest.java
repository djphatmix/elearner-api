package ls.co.elearner.profile.service;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.config.SmsService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfileServiceImplTest {

    private ProfileRepository profileRepository;
    private ProfileServiceImpl profileService;

    @BeforeEach
    void setUp() {
        profileRepository = mock(ProfileRepository.class);
        when(profileRepository.save(any(Profile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        profileService = new ProfileServiceImpl(profileRepository, new BCryptPasswordEncoder(), mock(SmsService.class), "https://elearner-ui.example.test");
    }

    @Test
    void createsAdministratorProfileWithNormalisedEmailAndAdminRole() {
        Account account = new Account();
        Instant createdAt = Instant.now();
        FirstAdministratorRequest request = new FirstAdministratorRequest("Jane", "Dlamini", "", "Jane@School.test", IdentificationType.ID, "9001015800088");

        profileService.createProfile(account, request, Role.ADMIN, createdAt);

        ArgumentCaptor<Profile> savedProfile = ArgumentCaptor.forClass(Profile.class);
        verify(profileRepository, atLeastOnce()).save(savedProfile.capture());
        assertEquals("jane@school.test", savedProfile.getValue().getEmailAddress());
        assertEquals("Jane", savedProfile.getValue().getFirstName());
        assertSame(account, savedProfile.getValue().getAccount());
        assertEquals(Role.ADMIN, savedProfile.getValue().getRole());
        assertNotNull(savedProfile.getValue().getPassword());
        assertEquals(AccountStatus.PENDING, savedProfile.getValue().getStatus());
        assertTrue(savedProfile.getValue().isMustChangePassword());
    }

    @Test
    void createsProfileWithOptionalDateOfBirth() {
        Account account = new Account();
        FirstAdministratorRequest request = new FirstAdministratorRequest("Jane", "Dlamini", "", "jane@school.test", IdentificationType.ID, "9001015800088");
        java.time.LocalDate dob = java.time.LocalDate.of(1990, 5, 1);

        profileService.createProfile(account, request, Role.ADMIN, Instant.now(), dob);

        ArgumentCaptor<Profile> savedProfile = ArgumentCaptor.forClass(Profile.class);
        verify(profileRepository, atLeastOnce()).save(savedProfile.capture());
        assertEquals(dob, savedProfile.getValue().getDateOfBirth());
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

    @Test
    void updatesProfileDetailsAndNormalisesEmailAddress() {
        Profile existing = new Profile();
        existing.setFirstName("Jane");
        existing.setLastName("Dlamini");
        existing.setEmailAddress("jane@school.test");
        when(profileRepository.findById(7L)).thenReturn(java.util.Optional.of(existing));
        when(profileRepository.save(existing)).thenReturn(existing);

        Profile updated = profileService.updateProfile(7L, "Janet", "Dube", "0821234567", "Janet@School.test", null);

        assertEquals("Janet", updated.getFirstName());
        assertEquals("Dube", updated.getLastName());
        assertEquals("0821234567", updated.getContactNumber());
        assertEquals("janet@school.test", updated.getEmailAddress());
    }

    @Test
    void rejectsUpdateWhenEmailAddressBelongsToAnotherProfile() {
        Profile existing = new Profile();
        existing.setEmailAddress("jane@school.test");
        when(profileRepository.findById(7L)).thenReturn(java.util.Optional.of(existing));
        when(profileRepository.existsByEmailAddress("mark@school.test")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class,
                () -> profileService.updateProfile(7L, "Jane", "Dlamini", "", "mark@school.test", null));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(profileRepository, never()).save(any(Profile.class));
    }

    @Test
    void returnsPagedProfilesForAccount() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Profile> page = new PageImpl<>(List.of(new Profile()));
        when(profileRepository.findByAccountId(3L, pageable)).thenReturn(page);

        Page<Profile> result = profileService.getProfilesByAccount(3L, pageable);

        assertSame(page, result);
        verify(profileRepository).findByAccountId(3L, pageable);
    }

    @Test
    void searchWithBlankTermReturnsAllProfilesForAccount() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Profile> page = new PageImpl<>(List.of(new Profile()));
        when(profileRepository.findByAccountId(3L, pageable)).thenReturn(page);

        Page<Profile> result = profileService.searchProfilesByAccount(3L, "   ", pageable);

        assertSame(page, result);
        verify(profileRepository).findByAccountId(3L, pageable);
        verify(profileRepository, never()).searchByAccountId(anyLong(), anyString(), any(Pageable.class));
    }

    @Test
    void searchWithTermDelegatesTrimmedTermToRepositoryScopedToAccount() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Profile> page = new PageImpl<>(List.of(new Profile()));
        when(profileRepository.searchByAccountId(3L, "dlamini", pageable)).thenReturn(page);

        Page<Profile> result = profileService.searchProfilesByAccount(3L, "  dlamini  ", pageable);

        assertSame(page, result);
        verify(profileRepository).searchByAccountId(3L, "dlamini", pageable);
        verify(profileRepository, never()).findByAccountId(anyLong(), any(Pageable.class));
    }
}
