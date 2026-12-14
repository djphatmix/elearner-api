package ls.co.elearner.auth.dto;

import ls.co.elearner.profile.enums.Role;

public record LoginResponse(
        String token,
        Long profileId,
        Long accountId,
        String firstName,
        String lastName,
        String emailAddress,
        Role role
) {
}
