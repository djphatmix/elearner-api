package ls.co.elearner.teacher.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateTeacherRequest(
        @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        @Email @Size(max = 120) String emailAddress,
        @Size(max = 40) String contactNumber
) {
}
