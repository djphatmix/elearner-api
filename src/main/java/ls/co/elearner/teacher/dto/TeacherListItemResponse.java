package ls.co.elearner.teacher.dto;

public record TeacherListItemResponse(
        Long id,
        Long profileId,
        Long accountId,
        String firstName,
        String lastName,
        String emailAddress,
        String contactNumber
) {
}
