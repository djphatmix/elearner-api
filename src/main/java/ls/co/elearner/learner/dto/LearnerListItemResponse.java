package ls.co.elearner.learner.dto;

import ls.co.elearner.learner.enums.Gender;
import ls.co.elearner.profile.enums.IdentificationType;

import java.time.Instant;
import java.time.LocalDate;

public record LearnerListItemResponse(
        Long id,
        Long profileId,
        Long accountId,
        String firstName,
        String lastName,
        String emailAddress,
        String contactNumber,
        Gender gender,
        LocalDate dateOfBirth,
        Long groupId,
        String groupName,
        Long gradeId,
        String gradeName,
        Instant creationDate,
        String createdBy,
        String studentNumber,
        IdentificationType identificationType,
        String identificationNumber
) {
}
