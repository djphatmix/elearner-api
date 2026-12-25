package ls.co.elearner.account.mapper;

import ls.co.elearner.account.dto.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.entity.Profile;

import java.time.Instant;

public final class AccountMapper {

    private AccountMapper() {
    }

    public static AccountListItemResponse toAccountListItemResponse(Account account, Profile administrator) {
        return new AccountListItemResponse(
                account.getId().toString(),
                account.getName(),
                account.getCreatedAt(),
                account.getAccountStatus(),
                administrator == null ? null : administrator.getFirstName(),
                administrator == null ? null : administrator.getLastName()
        );
    }

    public static AccountDetailResponse toAccountDetailResponse(Account account, Profile administrator) {
        AccountHolderResponse holder = administrator == null ? null : new AccountHolderResponse(
                administrator.getFirstName(),
                administrator.getLastName(),
                administrator.getContactNumber(),
                administrator.getEmailAddress()
        );

        SchoolDetailsResponse school = new SchoolDetailsResponse(
                account.getName(),
                account.getAccountType(),
                account.getRegistrationNumber(),
                account.getEmailAddress(),
                account.getContactNumber(),
                account.getWebsite(),
                account.getAddress(),
                account.getCity(),
                account.getProvince(),
                account.getPostalCode()
        );

        return new AccountDetailResponse(
                account.getId().toString(),
                account.getName(),
                account.getAccountStatus(),
                holder,
                school,
                account.getSchoolCode()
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
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setCreatedAt(createdAt);
        return account;
    }

    public static void updateAccountFromRequest(Account account, UpdateAccountRequest updateAccountRequest) {
        account.setName(updateAccountRequest.name());
        account.setAccountStatus(updateAccountRequest.status());
        if (updateAccountRequest.emailAddress() != null) account.setEmailAddress(updateAccountRequest.emailAddress());
        account.setContactNumber(updateAccountRequest.contactNumber());
        if (updateAccountRequest.registrationNumber() != null) account.setRegistrationNumber(updateAccountRequest.registrationNumber());
        if (updateAccountRequest.accountType() != null) account.setAccountType(updateAccountRequest.accountType());
        if (updateAccountRequest.website() != null) account.setWebsite(updateAccountRequest.website());
        if (updateAccountRequest.address() != null) account.setAddress(updateAccountRequest.address());
        if (updateAccountRequest.city() != null) account.setCity(updateAccountRequest.city());
        if (updateAccountRequest.province() != null) account.setProvince(updateAccountRequest.province());
        if (updateAccountRequest.postalCode() != null) account.setPostalCode(updateAccountRequest.postalCode());
    }
}
