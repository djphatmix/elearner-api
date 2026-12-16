package ls.co.elearner.profile.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateProfileRequest(
        @NotBlank(message = "The first name is required") @Size(max = 80, message = "The first name is too long")
        String firstName,

        @NotBlank(message = "The surname is required") @Size(max = 80, message = "The surname is too long")
        String lastName,

        @Size(max = 40, message = "The contact number is too long")
        String contactNumber,

        @NotBlank(message = "Enter a valid email address") @Email(message = "Enter a valid email address") @Size(max = 120, message = "The email address is too long")
        String emailAddress,

        LocalDate dateOfBirth
) {
}
