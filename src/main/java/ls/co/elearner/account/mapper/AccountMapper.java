package ls.co.elearner.account.mapper;

import ls.co.elearner.account.dto.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;

import java.time.Instant;

public final class AccountMapper {

    private AccountMapper() {
    }

    public static AccountListItemResponse toAccountListItemResponse(Account account) {
        return new AccountListItemResponse(
                account.getId().toString(),
                account.getName(),
                account.getCreatedAt(),
                account.getAccountStatus()
        );
    }

    public static AccountDetailResponse toAccountDetailResponse(Account account) {
        return new AccountDetailResponse(
                account.getId().toString(),
                account.getName(),
                account.getAccountStatus()
        );
    }

    public static Account toEntity(AccountDetailsRequest accountDetailsRequest, Instant createdAt) {
        Account account = new Account();
        account.setName(accountDetailsRequest.name());
        account.setRegistrationNumber(accountDetailsRequest.registrationNumber());
        account.setAccountType(accountDetailsRequest.accountType());
        account.setEmailAddress(accountDetailsRequest.emailAddress());
        account.setContactNumber(accountDetailsRequest.contactNumber());
        account.setWebsite(accountDetailsRequest.website());
        account.setAddress(accountDetailsRequest.address());
        account.setCity(accountDetailsRequest.city());
        account.setProvince(accountDetailsRequest.province());
        account.setPostalCode(accountDetailsRequest.postalCode());
        account.setPrincipal(accountDetailsRequest.principal());
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setCreatedAt(createdAt);
        return account;
    }

    public static void updateAccountFromRequest(Account account, UpdateAccountRequest updateAccountRequest) {
        account.setName(updateAccountRequest.name());
        account.setAccountStatus(updateAccountRequest.status());
        account.setEmailAddress(updateAccountRequest.emailAddress());
        account.setContactNumber(updateAccountRequest.contactNumber());
    }
}
