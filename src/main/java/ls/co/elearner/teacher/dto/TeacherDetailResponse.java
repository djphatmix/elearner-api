package ls.co.elearner.teacher.dto;

import ls.co.elearner.learner.enums.Gender;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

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
        List<TeacherQualificationDto> qualifications,
        List<TeacherSpecialityDto> specialities,
        Instant creationDate,
        String createdBy
) {
}
