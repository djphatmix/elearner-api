package ls.co.elearner.account.service;

import ls.co.elearner.account.dto.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.account.mapper.AccountMapper;
import ls.co.elearner.account.repository.AccountRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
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
        profileService.checkIfEmailAddressAlreadyExists(firstAdministratorRequest.emailAddress());

        Account account = AccountMapper.toEntity(createAccountRequest.accountDetailsRequest(), Instant.now());
        account = accountRepository.save(account);
        Profile administrator = profileService.createProfile(account, firstAdministratorRequest, Role.ADMIN, account.getCreatedAt());

        return AccountMapper.toAccountDetailResponse(account, administrator);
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
                .map(account -> AccountMapper.toAccountListItemResponse(
                        account, findFirstAdministrator(account.getId())))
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

        return AccountMapper.toAccountDetailResponse(account, findFirstAdministrator(accountId));
    }

    private Profile findFirstAdministrator(Long accountId) {
        List<Profile> administrators = profileRepository.findAdministratorsByAccountId(accountId);
        return administrators.isEmpty() ? null : administrators.get(0);
    }

    @Override
    @Transactional
    public AccountDetailResponse updateAccount(Long accountId, UpdateAccountRequest updateAccountRequest) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException("Account not found", HttpStatus.NOT_FOUND));

        // Verify email is available if it changed
        String oldEmail = account.getEmailAddress().toLowerCase();
        String newEmail = updateAccountRequest.emailAddress() == null
                ? oldEmail
                : updateAccountRequest.emailAddress().toLowerCase();
        if (!oldEmail.equals(newEmail)) {
            profileService.checkIfEmailAddressAlreadyExists(newEmail);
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

        // Persist the account holder's details only when they have changed
        Profile holder = administrators.isEmpty() ? null : administrators.get(0);
        if (holder != null) {
            boolean changed = false;
            if (!updateAccountRequest.firstName().equals(holder.getFirstName())) {
                holder.setFirstName(updateAccountRequest.firstName());
                changed = true;
            }
            if (!updateAccountRequest.lastName().equals(holder.getLastName())) {
                holder.setLastName(updateAccountRequest.lastName());
                changed = true;
            }
            if (updateAccountRequest.holderContactNumber() != null
                    && !updateAccountRequest.holderContactNumber().equals(holder.getContactNumber())) {
                holder.setContactNumber(updateAccountRequest.holderContactNumber());
                changed = true;
            }
            String newHolderEmail = updateAccountRequest.holderEmailAddress();
            if (newHolderEmail != null && !newHolderEmail.equalsIgnoreCase(holder.getEmailAddress())) {
                profileService.checkIfEmailAddressAlreadyExists(newHolderEmail.toLowerCase());
                holder.setEmailAddress(newHolderEmail.toLowerCase());
                changed = true;
            }
            if (changed) {
                profileRepository.save(holder);
            }
        }

        return AccountMapper.toAccountDetailResponse(account, findFirstAdministrator(accountId));
    }
}

