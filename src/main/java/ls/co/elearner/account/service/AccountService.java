package ls.co.elearner.account.service;

import ls.co.elearner.account.dto.*;
import ls.co.elearner.account.entity.Account;
import org.springframework.data.domain.Pageable;

public interface AccountService {

    AccountDetailResponse createAccount(CreateAccountRequest createAccountRequest);

    /** Lists all accounts paginated and searchable (SA-2). */
    AccountResponse listAccounts(String search, Pageable pageable);

    Account getAccount(Long accountId);

    /** Gets account details (SA-9). */
    AccountDetailResponse getAccountDetails(Long accountId);

    /** Updates account details and contact information (SA-9, SA-10), and returns the updated account. */
    AccountDetailResponse updateAccount(Long accountId, UpdateAccountRequest updateAccountRequest);
}
