package ls.co.elearner.account.controller;

import jakarta.validation.Valid;
import ls.co.elearner.account.dto.*;
import ls.co.elearner.account.service.AccountService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AccountDetailResponse createAccount(@Valid @RequestBody CreateAccountRequest createAccountRequest) {
        return accountService.createAccount(createAccountRequest);
    }

    @GetMapping
    public AccountResponse listAccounts(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return accountService.listAccounts(search, pageable);
    }

    @GetMapping("/{id}")
    public AccountDetailResponse getAccountDetails(@PathVariable Long id) {
        return accountService.getAccountDetails(id);
    }

    @PutMapping("/{id}")
    public AccountDetailResponse updateAccount(@PathVariable Long id,
                                                @Valid @RequestBody UpdateAccountRequest updateAccountRequest) {
        return accountService.updateAccount(id, updateAccountRequest);
    }
}
