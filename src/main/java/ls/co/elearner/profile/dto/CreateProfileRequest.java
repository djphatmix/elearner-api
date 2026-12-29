package ls.co.elearner.profile.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.profile.enums.Role;

import java.time.LocalDate;

public record CreateProfileRequest(
        @NotNull(message = "The account is required")
        Long accountId,

        @NotNull(message = "The role is required")
        Role role,

        @NotBlank(message = "The first name is required") @Size(max = 80, message = "The first name is too long")
        String firstName,

        @NotBlank(message = "The surname is required") @Size(max = 80, message = "The surname is too long")
        String lastName,

        @Size(max = 40, message = "The contact number is too long")
        String contactNumber,

        @NotBlank(message = "Enter a valid email address") @Email(message = "Enter a valid email address") @Size(max = 120, message = "The email address is too long")
        String emailAddress,

        LocalDate dateOfBirth,

        @NotNull(message = "The identification type is required")
        IdentificationType identificationType,

        @NotBlank(message = "The ID or passport number is required") @Size(max = 40, message = "The ID or passport number is too long")
        String identificationNumber
) {
}
