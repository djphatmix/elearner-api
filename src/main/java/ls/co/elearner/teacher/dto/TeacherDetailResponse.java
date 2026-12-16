package ls.co.elearner.teacher.dto;

import ls.co.elearner.learner.enums.Gender;

import java.time.Instant;
import java.time.LocalDate;

public record TeacherDetailResponse(
        Long id,
        Long profileId,
        Long accountId,
        String title,
        String firstName,
        String lastName,
        Gender gender,
        LocalDate dateOfBirth,
        String employeeNumber,
        LocalDate employmentDate,
        String emailAddress,
        String contactNumber,
        String address,
        String photo,
        Instant creationDate,
        String createdBy
) {
}
