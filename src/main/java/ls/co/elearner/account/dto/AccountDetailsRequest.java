package ls.co.elearner.account.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.account.enums.AccountType;

public record AccountDetailsRequest(
        @NotBlank(message = "School name is required") @Size(max = 120, message = "The school name is too long") String name,
        @NotNull(message = "The school type is required") @JsonProperty("type") AccountType accountType,
        @Size(max = 50, message = "The registration number is too long") String registrationNumber,
        @Size(max = 120, message = "The principal's name is too long") String principal,
        @Email(message = "Enter a valid school email address") @Size(max = 120, message = "The school email is too long") String emailAddress,
        @Size(max = 40, message = "The phone number is too long") String contactNumber,
        @Size(max = 255, message = "The website is too long") String website,
        @Size(max = 255, message = "The street address is too long") String address,
        @Size(max = 80, message = "The city is too long") String city,
        @Size(max = 80, message = "The province is too long") String province,
        @Size(max = 20, message = "The postal code is too long") String postalCode
) {
}
