package ls.co.elearner.learner.dto;

import ls.co.elearner.learner.enums.Gender;

import java.time.LocalDate;

public record LearnerListItemResponse(
        Long id,
        Long profileId,
        Long accountId,
        String admissionNumber,
        String firstName,
        String lastName,
        String emailAddress,
        String contactNumber,
        Gender gender,
        LocalDate dateOfBirth,
        String photo,
        Long groupId,
        String groupName,
        String gradeName
) {
}
