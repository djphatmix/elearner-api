package ls.co.elearner.account.dto;

import ls.co.elearner.account.enums.AccountStatus;

public record AccountDetailResponse(
        String id,
        String name,
        AccountStatus accountStatus,
        AccountHolderResponse accountHolder,
        SchoolDetailsResponse school,
        String schoolCode
) {
}
