package ls.co.elearner.account.dto;

public record AccountHolderResponse(
        String firstName,
        String lastName,
        String contactNumber,
        String emailAddress
) {
}
