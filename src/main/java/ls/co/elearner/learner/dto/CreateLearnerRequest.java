package ls.co.elearner.learner.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.learner.enums.Gender;

import java.time.LocalDate;

public record CreateLearnerRequest(
        @NotNull(message = "The school account is required") Long accountId,
        @NotBlank(message = "Admission number is required") @Size(max = 40) String admissionNumber,
        @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 80) String lastName,
        @NotBlank(message = "Email address is required") @Email @Size(max = 120) String emailAddress,
        @NotBlank(message = "Contact number is required") @Size(max = 40) String contactNumber,
        Gender gender,
        LocalDate dateOfBirth,
        @Size(max = 200000) String photo,
        Long groupId
) {
}
