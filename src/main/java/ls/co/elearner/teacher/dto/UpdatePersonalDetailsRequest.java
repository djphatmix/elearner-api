package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ls.co.elearner.learner.enums.Gender;

import java.time.LocalDate;

public record UpdatePersonalDetailsRequest(
        @Size(max = 20) String title,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        Gender gender,
        LocalDate dateOfBirth,
        @Size(max = 40) String employeeNumber,
        LocalDate employmentDate,
        @NotBlank @Email @Size(max = 120) String emailAddress,
        @Size(max = 40) String contactNumber,
        String address,
        String photo
) {
}
