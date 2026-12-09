package ls.co.elearner.account.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Creates an account with its first administrator. The JSON keys "administrator" and "school" are kept for the UI contract. */
public record CreateAccountRequest(
        @JsonProperty("administrator") @Valid @NotNull(message = "The first administrator is required") FirstAdministratorRequest firstAdministratorRequest,
        @JsonProperty("school") @Valid @NotNull(message = "The school details are required") AccountDetailsRequest accountDetailsRequest
) {
}
