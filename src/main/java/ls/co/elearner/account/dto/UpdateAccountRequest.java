package ls.co.elearner.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.account.enums.AccountStatus;

/** Update account details (SA-9). The super admin can edit account name, status, and contact details. */
public record UpdateAccountRequest(
        @NotBlank(message = "Account name is required") @Size(max = 120, message = "The account name is too long") String name,
        @NotNull(message = "Account status is required") AccountStatus status,
        @Email(message = "Enter a valid school email address") @Size(max = 120, message = "The school email is too long") String emailAddress,
        @Size(max = 40, message = "The contact number is too long") String contactNumber
) {
}
