package ls.co.elearner.account.dto;

import ls.co.elearner.account.enums.AccountType;

public record SchoolDetailsResponse(
        String name,
        AccountType accountType,
        String registrationNumber,
        String emailAddress,
        String contactNumber,
        String website,
        String address,
        String city,
        String province,
        String postalCode
) {
}
