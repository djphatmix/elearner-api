package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import ls.co.elearner.learner.enums.Gender;
import ls.co.elearner.profile.enums.IdentificationType;

import java.time.LocalDate;

public record UpdateTeacherRequest(
        @Size(max = 20) String title,
        @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        Gender gender,
        LocalDate dateOfBirth,
        @Size(max = 40) String employeeNumber,
        LocalDate employmentDate,
        @Email @Size(max = 120) String emailAddress,
        @Size(max = 40) String contactNumber,
        String address,
        String photo,
        IdentificationType identificationType,
        @Size(max = 40) String identificationNumber
) {
}
