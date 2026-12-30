package ls.co.elearner.learner.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import ls.co.elearner.learner.enums.Gender;
import ls.co.elearner.profile.enums.IdentificationType;

public record UpdateLearnerRequest(
        @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        @Email @Size(max = 120) String emailAddress,
        @Size(max = 40) String contactNumber,
        Gender gender,
        LocalDate dateOfBirth,
        Long groupId,
        Boolean slowLearner,
        Long subjectId,
        @Size(max = 13) String studentNumber,
        @Size(max = 120) String performedBy,
        Boolean unassignGroup,
        IdentificationType identificationType,
        @Size(max = 40) String identificationNumber
) {

    public UpdateLearnerRequest(String firstName, String lastName, String emailAddress, String contactNumber,
                                Gender gender, LocalDate dateOfBirth, Long groupId, Boolean slowLearner,
                                Long subjectId, String studentNumber, String performedBy) {
        this(firstName, lastName, emailAddress, contactNumber, gender, dateOfBirth, groupId, slowLearner,
                subjectId, studentNumber, performedBy, null, null, null);
    }
}
