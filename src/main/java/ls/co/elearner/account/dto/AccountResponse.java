package ls.co.elearner.account.dto;

import java.util.List;

/** Paginated response for accounts list (SA-2). */
public record AccountResponse(
        List<AccountListItemResponse> accounts,
        long total,
        int pageNumber,
        int pageSize
) {
}
