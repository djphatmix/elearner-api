package ls.co.elearner.account.service;

import ls.co.elearner.account.dto.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.account.mapper.AccountMapper;
import ls.co.elearner.account.repository.AccountRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.profile.service.ProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final ProfileRepository profileRepository;
    private final ProfileService profileService;

    public AccountServiceImpl(AccountRepository accountRepository, ProfileRepository profileRepository,
                             ProfileService profileService) {
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
        this.profileService = profileService;
    }

    @Override
    @Transactional
    public AccountDetailResponse createAccount(CreateAccountRequest createAccountRequest) {
        FirstAdministratorRequest firstAdministratorRequest = createAccountRequest.firstAdministratorRequest();
        profileService.assertEmailAddressAvailable(firstAdministratorRequest.emailAddress());

        Account account = AccountMapper.toEntity(createAccountRequest.accountDetailsRequest(), Instant.now());
        account = accountRepository.save(account);
        profileService.createProfile(account, firstAdministratorRequest, account.getCreatedAt());

        return AccountMapper.toAccountDetailResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse listAccounts(String search, Pageable pageable) {
        Page<Account> page;
        if (search != null && !search.isBlank()) {
            page = accountRepository.findBySearch(search, pageable);
        } else {
            page = accountRepository.findAll(pageable);
        }

        List<AccountListItemResponse> accounts = page.getContent().stream()
                .map(AccountMapper::toAccountListItemResponse)
                .toList();

        return new AccountResponse(
                accounts,
                page.getTotalElements(),
                pageable.getPageNumber(),
                pageable.getPageSize()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Account getAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException("Account not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public AccountDetailResponse getAccountDetails(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException("Account not found", HttpStatus.NOT_FOUND));

        return AccountMapper.toAccountDetailResponse(account);
    }

    @Override
    @Transactional
    public AccountDetailResponse updateAccount(Long accountId, UpdateAccountRequest updateAccountRequest) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException("Account not found", HttpStatus.NOT_FOUND));

        // Verify email is available if it changed
        String oldEmail = account.getEmailAddress().toLowerCase();
        String newEmail = updateAccountRequest.emailAddress().toLowerCase();
        if (!oldEmail.equals(newEmail)) {
            if (profileRepository.existsByEmailAddress(newEmail)) {
                throw new ApiException("Email address is already in use", HttpStatus.CONFLICT);
            }
        }

        // If suspending the account, all users of this school will be locked out (SA-10)
        boolean isSuspending = account.getAccountStatus() == AccountStatus.ACTIVE &&
                updateAccountRequest.status() == AccountStatus.SUSPENDED;

        AccountMapper.updateAccountFromRequest(account, updateAccountRequest);
        account = accountRepository.save(account);

        List<Profile> administrators = profileRepository.findAdministratorsByAccountId(accountId);

        // If email changed, update the matching administrator's profile email as well
        if (!oldEmail.equals(newEmail)) {
            for (Profile admin : administrators) {
                if (admin.getEmailAddress().equalsIgnoreCase(oldEmail)) {
                    admin.setEmailAddress(newEmail);
                    profileRepository.save(admin);
                    break;
                }
            }
        }

        return AccountMapper.toAccountDetailResponse(account);
    }
}

