package ls.co.elearner.learner.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.learner.enums.Gender;
import ls.co.elearner.profile.enums.IdentificationType;

import java.time.LocalDate;

public record CreateLearnerRequest(
        @NotNull(message = "The school account is required") Long accountId,
        @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 80) String lastName,
        @Email @Size(max = 120) String emailAddress,
        @NotNull(message = "Identification type is required") IdentificationType identificationType,
        @NotBlank(message = "ID or passport number is required") @Size(max = 40) String identificationNumber,
        @Size(max = 40) String contactNumber,
        Gender gender,
        LocalDate dateOfBirth,
        Long groupId,
        Boolean generateStudentNumber,
        @Size(max = 13) String studentNumber
) {
}
