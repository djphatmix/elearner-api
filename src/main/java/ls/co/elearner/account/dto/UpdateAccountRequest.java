package ls.co.elearner.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.account.enums.AccountType;

/** Update account details (SA-9). The super admin can edit account name, status, and contact details. */
public record UpdateAccountRequest(
        @NotBlank(message = "Account name is required") @Size(max = 120, message = "The account name is too long") String name,
        @NotNull(message = "Account status is required") AccountStatus status,
        @Email(message = "Enter a valid school email address") @Size(max = 120, message = "The school email is too long") String emailAddress,
        @Size(max = 40, message = "The contact number is too long") String contactNumber,
        @NotBlank(message = "The account holder's first name is required") @Size(max = 80, message = "The first name is too long") String firstName,
        @NotBlank(message = "The account holder's surname is required") @Size(max = 80, message = "The surname is too long") String lastName,
        @Email(message = "Enter a valid account holder email address") @Size(max = 120, message = "The holder email is too long") String holderEmailAddress,
        @Size(max = 40, message = "The holder contact number is too long") String holderContactNumber,
        @Size(max = 60, message = "The registration number is too long") String registrationNumber,
        AccountType accountType,
        @Size(max = 120, message = "The website is too long") String website,
        @Size(max = 255, message = "The address is too long") String address,
        @Size(max = 80, message = "The city is too long") String city,
        @Size(max = 80, message = "The province is too long") String province,
        @Size(max = 20, message = "The postal code is too long") String postalCode
) {
}
