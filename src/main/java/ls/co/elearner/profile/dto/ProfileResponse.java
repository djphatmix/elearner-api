package ls.co.elearner.profile.dto;

import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.enums.Role;

import java.time.Instant;
import java.time.LocalDate;

public record ProfileResponse(
        Long id,
        Long accountId,
        String firstName,
        String lastName,
        String contactNumber,
        String emailAddress,
        Role role,
        AccountStatus status,
        Instant createdAt,
        Instant lastLogin,
        LocalDate dateOfBirth
) {
}
