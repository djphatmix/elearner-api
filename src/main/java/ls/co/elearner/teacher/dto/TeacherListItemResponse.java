package ls.co.elearner.teacher.dto;

import java.time.Instant;

public record TeacherListItemResponse(
        Long id,
        Long profileId,
        Long accountId,
        String firstName,
        String lastName,
        String emailAddress,
        String contactNumber,
        Instant creationDate,
        String createdBy
) {
}
