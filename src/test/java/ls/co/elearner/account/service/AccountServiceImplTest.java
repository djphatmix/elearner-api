package ls.co.elearner.account.service;

import ls.co.elearner.account.dto.AccountDetailsRequest;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.account.dto.AccountDetailResponse;
import ls.co.elearner.account.dto.CreateAccountRequest;
import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.account.enums.AccountType;
import ls.co.elearner.account.repository.AccountRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.profile.service.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountServiceImplTest {

    private AccountRepository accountRepository;
    private ProfileRepository profileRepository;
    private ProfileService profileService;
    private AccountServiceImpl accountService;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        profileRepository = mock(ProfileRepository.class);
        profileService = mock(ProfileService.class);
        accountService = new AccountServiceImpl(accountRepository, profileRepository, profileService);
    }

    @Test
    void createsAccountThenAdministratorProfileLinkedToIt() {
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            ReflectionTestUtils.setField(account, "id", 1L);
            return account;
        });
        when(profileService.createProfile(any(Account.class), any(FirstAdministratorRequest.class),
                any(Role.class), any(Instant.class))).thenAnswer(invocation -> {
            Profile createdProfile = new Profile();
            ReflectionTestUtils.setField(createdProfile, "id", 2L);
            createdProfile.setAccount(invocation.getArgument(0));
            return createdProfile;
        });

        when(profileRepository.findAdministratorsByAccountId(1L)).thenReturn(List.of());

        CreateAccountRequest createAccountRequest = request(
                "Jane", "Dlamini", "Jane@School.test", "Riverside Primary", null);
        AccountDetailResponse createdAccount = accountService.createAccount(createAccountRequest);

        verify(profileService).checkIfEmailAddressAlreadyExists("Jane@School.test");
        ArgumentCaptor<Account> savedAccount = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(savedAccount.capture());
        assertEquals("Riverside Primary", savedAccount.getValue().getName());
        assertNull(savedAccount.getValue().getEmailAddress());
        assertEquals(AccountStatus.ACTIVE, savedAccount.getValue().getAccountStatus());

        verify(profileService).createProfile(
                savedAccount.getValue(), createAccountRequest.firstAdministratorRequest(),
                Role.ADMIN, savedAccount.getValue().getCreatedAt());
        assertEquals("1", createdAccount.id());
        assertEquals("Riverside Primary", createdAccount.name());
        assertEquals(AccountStatus.ACTIVE, createdAccount.accountStatus());
    }

    @Test
    void rejectsLoginAlreadyRegisteredAndStoresNothing() {
        doThrow(new ApiException("\"taken@school.test\" is already registered to another user", HttpStatus.CONFLICT))
                .when(profileService).checkIfEmailAddressAlreadyExists("jane@school.test");

        ApiException exception = assertThrows(ApiException.class,
                () -> accountService.createAccount(
                        request("Jane", "Dlamini", "jane@school.test", "Riverside Primary", "")));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(accountRepository, never()).save(any(Account.class));
        verify(profileService, never()).createProfile(any(), any(), any(), any());
    }

    private static CreateAccountRequest request(String firstName, String lastName, String email, String accountName, String accountEmail) {
        return new CreateAccountRequest(
                new FirstAdministratorRequest(firstName, lastName, "", email, IdentificationType.ID, "9001015800088"),
                new AccountDetailsRequest(accountName, AccountType.PRIMARY, "", accountEmail, "", "", "", "", "", ""));
    }
}
