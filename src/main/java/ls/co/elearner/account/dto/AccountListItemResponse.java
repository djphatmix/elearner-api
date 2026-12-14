package ls.co.elearner.account.dto;

import ls.co.elearner.account.enums.AccountStatus;

import java.time.Instant;

public record AccountListItemResponse(
        String id,
        String name,
        Instant createdAt,
        AccountStatus status,
        String holderFirstName,
        String holderLastName
) {
}
