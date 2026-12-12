package ls.co.elearner.account.dto;

import ls.co.elearner.account.enums.AccountStatus;

import java.time.Instant;

/** An account in the accounts list (SA-2). The holder names are empty when the account has no administrator. */
public record AccountListItemResponse(
        String id,
        String name,
        Instant createdAt,
        AccountStatus status,
        String holderFirstName,
        String holderLastName
) {
}
