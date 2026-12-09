package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTeacherRequest(
        @NotNull(message = "The school account is required") Long accountId,
        @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 80) String lastName,
        @NotBlank(message = "Email address is required") @Email @Size(max = 120) String emailAddress,
        @NotBlank(message = "Contact number is required") @Size(max = 40) String contactNumber
) {
}
